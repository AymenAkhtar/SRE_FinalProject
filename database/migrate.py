"""Migrates the legacy .dat files into pos.db (SQLite).
Run from the project root:  python database/migrate.py data-sample pos.db
"""
import csv, hashlib, os, sqlite3, sys

DATA = sys.argv[1] if len(sys.argv) > 1 else "data-sample"
DB = sys.argv[2] if len(sys.argv) > 2 else "pos.db"
HERE = os.path.dirname(os.path.abspath(__file__))
SPELLING = {"Sovenirs": "Souvenirs", "momento": "memento", "Stationary": "Stationery"}  # D8
report = []

def read(name):
    """Reads a legacy CSV file, fixing broken UTF-8 quotes (D8)."""
    path = os.path.join(DATA, name)
    with open(path, encoding="utf-8", errors="replace") as f:
        text = f.read().replace("â€™", "'").replace("’", "'")
    for wrong, right in SPELLING.items():
        text = text.replace(wrong, right)
    return [row for row in csv.reader(text.splitlines()) if row and row[0].strip()]

def hash_password(pw):
    salt = os.urandom(8).hex()
    return salt + ":" + hashlib.sha256((salt + pw).encode()).hexdigest()

def main():
    if os.path.exists(DB):
        os.remove(DB)
    con = sqlite3.connect(DB)
    con.execute("PRAGMA foreign_keys = ON")
    con.executescript(open(os.path.join(HERE, "schema.sql")).read())
    with con:  # one transaction: all or nothing
        for name, pw in read("Storekeepers.dat"):
            con.execute("INSERT INTO store_keeper VALUES (?,?)", (name, hash_password(pw)))
        for code, name in read("Category.dat"):
            con.execute("INSERT INTO category VALUES (?,?)", (code, name))
        # vendors: 5 duplicated files -> 1 vendor table + link table (D3)
        for code, in con.execute("SELECT code FROM category").fetchall():
            f = "Vendors%s.dat" % code
            if not os.path.exists(os.path.join(DATA, f)):
                continue
            for pref, (vname, vdesc) in enumerate(read(f), 1):
                con.execute("INSERT OR IGNORE INTO vendor(name, description) VALUES (?,?)", (vname, vdesc))
                vid = con.execute("SELECT vendor_id FROM vendor WHERE name=?", (vname,)).fetchone()[0]
                con.execute("INSERT INTO category_vendor VALUES (?,?,?)", (code, vid, pref))
        for pid, name, desc, qty, price, barcode, thr, reorder in read("Products.dat"):
            con.execute("INSERT INTO product VALUES (?,?,?,?,?,?,?,?,?)",
                        (pid, pid.split("/")[0], name, desc, int(qty), round(float(price), 2), barcode, int(thr), int(reorder)))
        for name, mid, pts in read("Members.dat"):
            pts = int(pts)
            con.execute("INSERT INTO member VALUES (?,?,?,?)", (mid, name, max(pts, 0), 0 if pts == -1 else 1))
        for code, desc, start, period, pct, aud in read("Discounts.dat"):
            con.execute("INSERT INTO discount VALUES (?,?,?,?,?,?)",
                        (code, desc, None if start == "ALWAYS" else start,
                         None if period == "ALWAYS" else int(period), int(pct),
                         "MEMBER" if aud == "M" else "ALL"))
        for tid, pid, cust, qty, date in read("Transactions.dat"):
            member = None if cust == "PUBLIC" else cust
            con.execute("INSERT OR IGNORE INTO sales_transaction VALUES (?,?,?)", (int(tid), member, date))
            price = con.execute("SELECT price FROM product WHERE product_id=?", (pid,)).fetchone()[0]
            con.execute("INSERT INTO transaction_item VALUES (?,?,?,?)", (int(tid), pid, int(qty), price))
        # D6: a member with -1 ("never bought") who owns a transaction
        fixed = con.execute("""UPDATE member SET has_purchased = 1 WHERE has_purchased = 0
                               AND member_id IN (SELECT member_id FROM sales_transaction)""").rowcount
        report.append("D6 members corrected (had -1 but own a sale): %d" % fixed)
    for t in ["store_keeper", "category", "vendor", "category_vendor", "product",
              "member", "discount", "sales_transaction", "transaction_item"]:
        report.append("%-18s %d rows" % (t, con.execute("SELECT COUNT(*) FROM " + t).fetchone()[0]))
    print("\n".join(report))

if __name__ == "__main__":
    main()
