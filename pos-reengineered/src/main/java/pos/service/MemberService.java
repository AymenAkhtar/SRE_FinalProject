package pos.service;

import java.util.List;
import java.util.Optional;

import pos.domain.Customer;
import pos.domain.Member;
import pos.domain.PublicCustomer;
import pos.repository.MemberRepository;
import pos.service.event.EventBus;
import pos.service.event.Topic;

/** Member registration and lookup (legacy: MemberManager). */
public class MemberService {
    private final MemberRepository members;
    private final EventBus events;

    public MemberService(MemberRepository members, EventBus events) {
        this.members = members;
        this.events = events;
    }

    public List<Member> listMembers() {
        return members.findAll();
    }

    public Optional<Member> findMember(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return members.findById(id.trim());
    }

    /**
     * Blank ID means a public (walk-in) customer; otherwise the member must exist.
     * Legacy CheckoutPanel did this check in the UI button handler.
     */
    public Customer resolveCustomer(String memberIdOrBlank) {
        if (memberIdOrBlank == null || memberIdOrBlank.isBlank()) return PublicCustomer.getInstance();
        return findMember(memberIdOrBlank)
                .orElseThrow(() -> new ValidationException("Member ID is not valid"));
    }

    public Member register(String id, String name) {
        if (id == null || id.isBlank())
            throw new ValidationException("Member ID field is blank. Please input again");
        if (members.findById(id.trim()).isPresent())
            throw new ValidationException("Member ID " + id.trim() + " already existed. Please input again");
        if (name == null || name.isBlank())
            throw new ValidationException("Member name is blank. Please input again");

        Member member = Member.newMember(id, name);
        members.insert(member);
        events.publish(Topic.MEMBER);
        return member;
    }
}
