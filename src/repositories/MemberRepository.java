package repositories;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import db.Database;
import models.Member;

// Data access for the Members table.
public class MemberRepository implements IMemberRepository {

    private static final String SELECT_MEMBER =
            "SELECT MemberId, FullName, Email, Phone, "
            + "       CONVERT(VARCHAR(10), JoinDate, 120) AS JoinDate, "
            + "       CAST(IsActive AS INT) AS IsActive "
            + "FROM Members ";

    private Member toMember(HashMap<String, String> r) {
        Member m = new Member();
        m.id = Database.toInt(r, "MemberId");
        m.fullName = Database.toStr(r, "FullName");
        m.email = Database.toStr(r, "Email");
        m.phone = Database.toStr(r, "Phone");
        m.joinDate = Database.toStr(r, "JoinDate");
        m.active = Database.toInt(r, "IsActive") == 1;
        return m;
    }

    // Returns the new MemberId.
    public int add(Member m) {
        List<HashMap<String, String>> rows = Database.query(
                "INSERT INTO Members (FullName, Email, Phone) OUTPUT INSERTED.MemberId VALUES (?, ?, ?)",
                m.fullName, m.email, m.phone);
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "MemberId");
    }

    public void update(Member m) {
        Database.execute(
                "UPDATE Members SET FullName = ?, Email = ?, Phone = ? WHERE MemberId = CAST(? AS INT)",
                m.fullName, m.email, m.phone, String.valueOf(m.id));
    }

    public void setActive(int memberId, boolean active) {
        Database.execute(
                "UPDATE Members SET IsActive = CAST(? AS BIT) WHERE MemberId = CAST(? AS INT)",
                active ? "1" : "0", String.valueOf(memberId));
    }

    // Returns null if the member does not exist.
    public Member getById(int memberId) {
        List<HashMap<String, String>> rows = Database.query(
                SELECT_MEMBER + "WHERE MemberId = CAST(? AS INT)", String.valueOf(memberId));
        if (rows.isEmpty()) {
            return null;
        }
        return toMember(rows.get(0));
    }

    public List<Member> getAll() {
        List<Member> list = new ArrayList<Member>();
        for (HashMap<String, String> r : Database.query(SELECT_MEMBER + "ORDER BY MemberId")) {
            list.add(toMember(r));
        }
        return list;
    }

    // Search by name / email / phone.
    public List<Member> search(String keyword) {
        String like = "%" + keyword + "%";
        List<Member> list = new ArrayList<Member>();
        for (HashMap<String, String> r : Database.query(
                SELECT_MEMBER + "WHERE FullName LIKE ? OR Email LIKE ? OR Phone LIKE ? ORDER BY FullName",
                like, like, like)) {
            list.add(toMember(r));
        }
        return list;
    }
}
