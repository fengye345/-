package cn.travelog.core;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Seeds only system content (cities and RAG knowledge); never seeds user history. */
@Component
public class CoreSeeder implements ApplicationRunner {
    private final CoreRepository repo;

    public CoreSeeder(CoreRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repo.countCities() == 0) {
            seed("330100", "杭州", "浙江省");
            seed("110100", "北京", "北京市");
            seed("310100", "上海", "上海市");
            seed("510100", "成都", "四川省");
            seed("350200", "厦门", "福建省");
            seed("532900", "大理", "云南省");
            seed("430100", "长沙", "湖南省");
            seed("530100", "昆明", "云南省");
        }
        if (repo.countKnowledge() == 0) {
            Instant now = Instant.now();
            knowledge("330100", "杭州", "西湖",
                    "西湖是杭州的城市湖泊，适合步行与骑行。湖区周边有断桥、苏堤、白堤等公共空间；节假日人流较大，建议错峰并优先公共交通。",
                    "杭州市文化广电旅游局公开资料", now);
            knowledge("330100", "杭州", "灵隐寺",
                    "灵隐寺位于西湖以西，属于宗教场所。进入需遵守场所着装与拍摄规定；开放时间与门票以官方当日公告为准。",
                    "灵隐寺官方公开信息", now);
            knowledge("110100", "北京", "故宫博物院",
                    "故宫博物院位于北京中轴线，实行实名预约。开放时间、闭馆日与门票以故宫博物院官方公告为准；建议提前预约并携带有效证件。",
                    "故宫博物院官方公开信息", now);
            knowledge("110100", "北京", "景山公园",
                    "景山公园位于故宫北侧，可俯瞰中轴线。公园开放时间随季节调整，以公园官方公告为准。",
                    "北京市公园管理中心公开信息", now);
        }
    }

    private void seed(String adcode, String name, String province) {
        repo.seedCity(adcode, name, province);
    }

    private void knowledge(String adcode, String city, String spot, String content, String source, Instant at) {
        repo.seedKnowledge(adcode, city, spot, content, source, at);
    }
}
