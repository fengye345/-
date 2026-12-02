package cn.travelog.core;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static cn.travelog.core.CoreModels.*;

/** PostgreSQL primary store for the four core features. */
@Repository
public class CoreRepository {
    private final JdbcTemplate jdbc;

    public CoreRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    private static final RowMapper<UserRow> USER = (rs, n) -> new UserRow(
            rs.getString("id"), rs.getString("phone"), rs.getString("nickname"),
            rs.getBoolean("adult"), instant(rs, "created_at"));

    private static final RowMapper<CityRow> CITY = (rs, n) -> new CityRow(
            rs.getString("adcode"), rs.getString("name"), rs.getString("province"));

    private static final RowMapper<VisitRow> VISIT = (rs, n) -> new VisitRow(
            rs.getString("id"), rs.getString("user_id"), rs.getString("city_adcode"),
            rs.getString("city_name"), instant(rs, "arrived_at"), rs.getString("method"));

    private static final RowMapper<BoxRow> BOX = (rs, n) -> new BoxRow(
            rs.getString("id"), rs.getString("owner_id"), rs.getString("city_adcode"),
            rs.getString("city_name"), rs.getString("title"), rs.getString("privacy"),
            rs.getString("status"), instant(rs, "created_at"), instant(rs, "updated_at"));

    private static final RowMapper<MediaRow> MEDIA = (rs, n) -> new MediaRow(
            rs.getString("id"), rs.getString("box_id"), rs.getString("object_key"),
            instant(rs, "created_at"));

    private static final RowMapper<ShareLinkRow> LINK = (rs, n) -> new ShareLinkRow(
            rs.getString("id"), rs.getString("box_id"), rs.getString("token"),
            instant(rs, "expires_at"), instant(rs, "revoked_at"));

    private static final RowMapper<ShareSessionRow> SESSION = (rs, n) -> new ShareSessionRow(
            rs.getString("id"), rs.getString("user_id"), rs.getString("city_adcode"),
            rs.getString("city_name"), instant(rs, "expires_at"),
            rs.getString("status"), instant(rs, "created_at"));

    private static final RowMapper<TeamRow> TEAM = (rs, n) -> new TeamRow(
            rs.getString("id"), rs.getString("owner_id"), rs.getString("city_adcode"),
            rs.getString("city_name"), instant(rs, "created_at"));

    private static final RowMapper<KnowledgeRow> KNOWLEDGE = (rs, n) -> new KnowledgeRow(
            rs.getString("id"), rs.getString("city_adcode"), rs.getString("city_name"),
            rs.getString("spot"), rs.getString("content"), rs.getString("source"),
            instant(rs, "updated_at"));

    public Optional<UserRow> userByPhone(String phone) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_users WHERE phone = ?", USER, phone));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<UserRow> userById(String id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_users WHERE id = ?", USER, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public UserRow createUser(String phone, String nickname, boolean adult) {
        String id = "u_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        jdbc.update("INSERT INTO core_users (id, phone, nickname, adult, created_at) VALUES (?,?,?,?,?)",
                id, phone, nickname, adult, Timestamp.from(Instant.now()));
        return userById(id).orElseThrow();
    }

    public List<CityRow> cities() {
        return jdbc.query("SELECT * FROM core_cities ORDER BY adcode", CITY);
    }

    public Optional<CityRow> city(String adcode) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_cities WHERE adcode = ?", CITY, adcode));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<VisitRow> visitsOf(String userId) {
        return jdbc.query("SELECT * FROM core_visits WHERE user_id = ? ORDER BY arrived_at DESC",
                VISIT, userId);
    }

    public boolean hasVisitOnDate(String userId, String cityAdcode, Instant dayStart, Instant dayEnd) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM core_visits WHERE user_id=? AND city_adcode=? AND arrived_at>=? AND arrived_at<?",
                Integer.class, userId, cityAdcode, Timestamp.from(dayStart), Timestamp.from(dayEnd));
        return count != null && count > 0;
    }

    public VisitRow addVisit(String userId, CityRow city, Instant arrivedAt, String method) {
        String id = "v_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        jdbc.update("INSERT INTO core_visits (id,user_id,city_adcode,city_name,arrived_at,method) VALUES (?,?,?,?,?,?)",
                id, userId, city.adcode(), city.name(), Timestamp.from(arrivedAt), method);
        return new VisitRow(id, userId, city.adcode(), city.name(), arrivedAt, method);
    }

    public List<BoxRow> boxesOf(String ownerId) {
        return jdbc.query("SELECT * FROM core_memory_boxes WHERE owner_id=? ORDER BY updated_at DESC",
                BOX, ownerId);
    }

    public Optional<BoxRow> box(String id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_memory_boxes WHERE id=?", BOX, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public BoxRow createBox(String ownerId, CityRow city, String title) {
        String id = "b_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        Instant now = Instant.now();
        jdbc.update("INSERT INTO core_memory_boxes (id,owner_id,city_adcode,city_name,title,privacy,status,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?,?)",
                id, ownerId, city.adcode(), city.name(), title, "PRIVATE", "DRAFT",
                Timestamp.from(now), Timestamp.from(now));
        return new BoxRow(id, ownerId, city.adcode(), city.name(), title, "PRIVATE", "DRAFT", now, now);
    }

    public List<MediaRow> mediaOf(String boxId) {
        return jdbc.query("SELECT * FROM core_media_assets WHERE box_id=? ORDER BY created_at", MEDIA, boxId);
    }

    public ShareLinkRow createShareLink(String boxId, Instant expiresAt) {
        String id = "sl_" + UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        String token = UUID.randomUUID().toString().replace("-", "");
        jdbc.update("INSERT INTO core_share_links (id,box_id,token,expires_at) VALUES (?,?,?,?)",
                id, boxId, token, Timestamp.from(expiresAt));
        return new ShareLinkRow(id, boxId, token, expiresAt, null);
    }

    public Optional<ShareLinkRow> shareLink(String token) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_share_links WHERE token=?", LINK, token));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public void revokeShareLink(String boxId) {
        jdbc.update("UPDATE core_share_links SET revoked_at=? WHERE box_id=? AND revoked_at IS NULL",
                Timestamp.from(Instant.now()), boxId);
    }

    public ShareSessionRow createShareSession(String userId, CityRow city, Instant expiresAt) {
        String id = "ss_" + UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        Instant now = Instant.now();
        jdbc.update("INSERT INTO core_share_sessions (id,user_id,city_adcode,city_name,expires_at,status,created_at) VALUES (?,?,?,?,?,?,?)",
                id, userId, city.adcode(), city.name(), Timestamp.from(expiresAt), "ACTIVE", Timestamp.from(now));
        return new ShareSessionRow(id, userId, city.adcode(), city.name(), expiresAt, "ACTIVE", now);
    }

    public Optional<ShareSessionRow> shareSession(String id) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT * FROM core_share_sessions WHERE id=?", SESSION, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<ShareSessionRow> activeShareSessions(String cityAdcode, Instant now) {
        return jdbc.query("SELECT * FROM core_share_sessions WHERE city_adcode=? AND status='ACTIVE' AND expires_at>? ORDER BY created_at DESC",
                SESSION, cityAdcode, Timestamp.from(now));
    }

    public boolean like(String sessionId, String fromUserId, String toUserId) {
        try {
            jdbc.update("INSERT INTO core_share_likes (id,session_id,from_user_id,to_user_id,created_at) VALUES (?,?,?,?,?)",
                    "lk_" + UUID.randomUUID().toString().replace("-", "").substring(0, 18),
                    sessionId, fromUserId, toUserId, Timestamp.from(Instant.now()));
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public boolean mutualLike(String sessionId, String a, String b) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM core_share_likes WHERE session_id=? AND from_user_id=? AND to_user_id=?",
                Integer.class, sessionId, b, a);
        return count != null && count > 0;
    }

    public TeamRow createTeam(String ownerId, CityRow city) {
        String id = "t_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        Instant now = Instant.now();
        jdbc.update("INSERT INTO core_teams (id,owner_id,city_adcode,city_name,created_at) VALUES (?,?,?,?,?)",
                id, ownerId, city.adcode(), city.name(), Timestamp.from(now));
        addTeamMember(id, ownerId);
        return new TeamRow(id, ownerId, city.adcode(), city.name(), now);
    }

    public void addTeamMember(String teamId, String userId) {
        try {
            jdbc.update("INSERT INTO core_team_members (id,team_id,user_id,joined_at) VALUES (?,?,?,?)",
                    "tm_" + UUID.randomUUID().toString().replace("-", "").substring(0, 18),
                    teamId, userId, Timestamp.from(Instant.now()));
        } catch (DuplicateKeyException ignored) {
            // idempotent join
        }
    }

    public List<KnowledgeRow> knowledgeByCity(String cityAdcode) {
        return jdbc.query("SELECT * FROM core_knowledge_chunks WHERE city_adcode=? ORDER BY spot",
                KNOWLEDGE, cityAdcode);
    }

    public int countCities() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM core_cities", Integer.class);
        return n == null ? 0 : n;
    }

    public void seedCity(String adcode, String name, String province) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM core_cities WHERE adcode=?", Integer.class, adcode);
        if (n == null || n == 0) {
            jdbc.update("INSERT INTO core_cities (adcode,name,province) VALUES (?,?,?)", adcode, name, province);
        }
    }

    public int countKnowledge() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM core_knowledge_chunks", Integer.class);
        return n == null ? 0 : n;
    }

    public void seedKnowledge(String cityAdcode, String cityName, String spot, String content,
                              String source, Instant updatedAt) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM core_knowledge_chunks WHERE city_adcode=? AND spot=?", Integer.class,
                cityAdcode, spot);
        if (n == null || n == 0) {
            jdbc.update("INSERT INTO core_knowledge_chunks (id,city_adcode,city_name,spot,content,source,updated_at) VALUES (?,?,?,?,?,?,?)",
                    "k_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                    cityAdcode, cityName, spot, content, source, Timestamp.from(updatedAt));
        }
    }
}
