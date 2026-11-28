"""Section 11.1 - migration checks on pos.db (run after migrate.py).
Usage: python database\test_migration.py pos.db
"""
import sqlite3, sys

db = sys.argv[1] if len(sys.argv) > 1 else "pos.db"
con = sqlite3.connect(db)
q = lambda sql: con.execute(sql).fetchone()[0]

tests = [
 ("T1", "Row counts: store_keeper=2", q("SELECT COUNT(*) FROM store_keeper") == 2),
 ("T2", "Row counts: category=5, product=10", q("SELECT COUNT(*) FROM category") == 5 and q("SELECT COUNT(*) FROM product") == 10),
 ("T3", "Row counts: member=11, discount=5", q("SELECT COUNT(*) FROM member") == 11 and q("SELECT COUNT(*) FROM discount") == 5),
 ("T4", "Row counts: sales_transaction=3, transaction_item=4", q("SELECT COUNT(*) FROM sales_transaction") == 3 and q("SELECT COUNT(*) FROM transaction_item") == 4),
 ("T5", "D3: 5 vendor files merged into 4 unique vendors, 20 links", q("SELECT COUNT(*) FROM vendor") == 4 and q("SELECT COUNT(*) FROM category_vendor") == 20),
 ("T6", "D2: no negative loyalty points", q("SELECT COUNT(*) FROM member WHERE loyalty_points < 0") == 0),
 ("T7", "D6: every member who owns a sale has has_purchased = 1",
     q("SELECT COUNT(*) FROM member m WHERE has_purchased = 0 AND EXISTS (SELECT 1 FROM sales_transaction t WHERE t.member_id = m.member_id)") == 0),
 ("T8", "PUBLIC customer stored as NULL, not as text", q("SELECT COUNT(*) FROM sales_transaction WHERE member_id = 'PUBLIC'") == 0),
 ("T9", "D7: no clear-text passwords (all salt:hash)", q("SELECT COUNT(*) FROM store_keeper WHERE password_hash NOT LIKE '%:%' OR length(password_hash) < 60") == 0),
 ("T10", "D8: no encoding errors or misspellings left",
     q("SELECT COUNT(*) FROM vendor WHERE name LIKE '%â€%' OR description LIKE '%â€%' OR description LIKE '%Sovenir%'") == 0
     and q("SELECT COUNT(*) FROM product WHERE description LIKE '%momento%'") == 0),
 ("T11", "Referential integrity: no foreign-key violations", len(con.execute("PRAGMA foreign_key_check").fetchall()) == 0),
 ("T12", "Every product belongs to an existing category",
     q("SELECT COUNT(*) FROM product p LEFT JOIN category c ON p.category_code = c.code WHERE c.code IS NULL") == 0),
]

passed = 0
for tid, name, ok in tests:
    print(f"{tid:4} {'PASS' if ok else 'FAIL'}  {name}")
    passed += ok
print(f"\n{passed}/{len(tests)} tests passed")
