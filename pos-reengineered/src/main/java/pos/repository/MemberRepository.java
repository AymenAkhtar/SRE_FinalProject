package pos.repository;

import java.util.List;
import java.util.Optional;

import pos.domain.Member;

public interface MemberRepository {
    List<Member> findAll();
    Optional<Member> findById(String id);
    void insert(Member member);
    /** Persists loyalty points and purchase flag. */
    void update(Member member);
}
