package repositories;

import java.util.List;

import models.Member;

/**
 * Abstraction for member persistence (DIP).
 */
public interface IMemberRepository {
    int add(Member member);
    void update(Member member);
    void setActive(int memberId, boolean active);
    Member getById(int memberId);
    List<Member> getAll();
    List<Member> search(String keyword);
}
