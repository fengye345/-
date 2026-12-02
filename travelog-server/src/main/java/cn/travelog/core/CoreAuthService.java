package cn.travelog.core;

import cn.travelog.common.ApiException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

import static cn.travelog.core.CoreModels.UserRow;

@Service
public class CoreAuthService {
    private final CoreRepository repo;
    private final CoreSessionStore sessions;

    public CoreAuthService(CoreRepository repo, CoreSessionStore sessions) {
        this.repo = repo;
        this.sessions = sessions;
    }

    public Map<String, Object> login(String phone, String code) {
        if (phone == null || !phone.matches("^1\\d{10}$")) {
            throw ApiException.unprocessable("AUTH_422_01", "手机号格式不正确");
        }
        if (!"123456".equals(code)) {
            throw new ApiException(401, "AUTH_401_02", "验证码不正确");
        }
        UserRow user = repo.userByPhone(phone).orElseGet(() ->
                repo.createUser(phone, "旅行者" + phone.substring(7), true));
        String token = sessions.create(user.id());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("tokenType", "Bearer");
        data.put("user", view(user));
        return data;
    }

    public Map<String, Object> me(String userId) {
        UserRow user = repo.userById(userId)
                .orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        return view(user);
    }

    public void logout(String token) {
        sessions.delete(token);
    }

    private Map<String, Object> view(UserRow user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.id());
        m.put("phone", user.phone().substring(0, 3) + "****" + user.phone().substring(7));
        m.put("nickname", user.nickname());
        m.put("adult", user.adult());
        return m;
    }
}
