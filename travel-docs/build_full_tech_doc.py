# -*- coding: utf-8 -*-
"""Build the consolidated Travelog technical document (DOCX + PDF)."""
import json
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from docx.shared import Pt, Cm
from docx.enum.text import WD_TAB_ALIGNMENT, WD_TAB_LEADER
import docx_kit as K
import pdf_text

OUT = os.path.join(HERE, "04-Travelog-技术文档.docx")
PDF = os.path.join(HERE, "04-Travelog-技术文档.pdf")
TOC_JSON = os.path.join(HERE, "toc-full.json")
ASSETS = os.path.join(HERE, "assets")

NODE = r"C:\Users\ASUS\AppData\Local\Programs\DeepSeek Harness\resources\runtime\primary-runtime\dependencies\node\bin\node.exe"
CLI = r"C:\Users\ASUS\AppData\Local\Programs\DeepSeek Harness\resources\app.asar.unpacked\dsh\node_modules\@deepseek-ai\libreoffice-kit\lib\cli.js"

ENTRIES = None


def table(headers, rows, widths=None, **opts):
    K.table(DOC, headers, rows, widths, **opts)


def p(text):
    K.p(DOC, text)


def h1(text):
    K.h1pb(DOC, text)


def h2(text):
    K.h2(DOC, text)


def bullets(items):
    K.bullets(DOC, items)


def code(text):
    K.code(DOC, text)


def callout(title, text, kind="info"):
    K.callout(DOC, title, text, kind)


def caption(text):
    K.caption(DOC, text)


def fix_header_footer():
    sec = DOC.sections[0]
    for para in sec.header.paragraphs:
        for run in para.runs:
            if "V1.0" in run.text:
                run.text = "V1.1 · 2026-11"
    for para in sec.footer.paragraphs:
        for run in para.runs:
            if "机密" in run.text:
                run.text = run.text.replace("旅迹 Travelog · 机密 · 仅限项目组内部使用", "旅迹 Travelog · 技术文档")


def compact_toc(entries):
    """Two-column TOC that stays on one page for ~80 headings."""
    title = DOC.add_paragraph()
    title.paragraph_format.space_before = Pt(0)
    title.paragraph_format.space_after = Pt(10)
    r = title.add_run("目  录")
    K._set_font(r, 18, True, K.JADE)

    if not entries:
        p = DOC.add_paragraph()
        r = p.add_run("目录页（构建时自动生成）")
        K._set_font(r, 9, False, K.MUTED)
        DOC.add_page_break()
        return

    table = DOC.add_table(rows=1, cols=2)
    table.autofit = False
    K._table_no_borders(table)
    K._cell_margins(table, top=0, bottom=0, left=0, right=140)
    half = (len(entries) + 1) // 2
    cols = [entries[:half], entries[half:]]
    for ci, group in enumerate(cols):
        cell = table.cell(0, ci)
        cell.width = Cm(8.4)
        first = True
        for level, text, page in group:
            para = cell.paragraphs[0] if first else cell.add_paragraph()
            first = False
            pf = para.paragraph_format
            pf.space_before = Pt(1.8 if level == 1 else 0)
            pf.space_after = Pt(0)
            pf.line_spacing = 1.0
            pf.tab_stops.add_tab_stop(Cm(7.8), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
            if level == 2:
                pf.left_indent = Cm(0.3)
            r1 = para.add_run(text)
            K._set_font(r1, 8.3 if level == 1 else 7.4, level == 1, K.JADE if level == 1 else K.INK2)
            r2 = para.add_run("\t")
            K._set_font(r2, 7.2, False, K.MUTED)
            r3 = para.add_run(str(page or "—"))
            K._set_font(r3, 7.2, level == 1, K.JADE if level == 1 else K.MUTED)

    note = DOC.add_paragraph()
    note.paragraph_format.space_before = Pt(6)
    r = note.add_run("页码与正文页脚一致；章节顺序即阅读顺序。")
    K._set_font(r, 7.6, False, K.MUTED)
    DOC.add_page_break()


def build():
    global DOC
    DOC = K.new_doc("旅迹 Travelog 技术文档", "从空账号开始的旅行记录 App")
    K.header_footer(DOC, "旅迹 Travelog · 技术文档")
    fix_header_footer()

    K.cover(
        DOC,
        "TECHNICAL DOCUMENT · 技术文档",
        "旅迹 Travelog 技术文档",
        "React 19 + TypeScript + Capacitor / Spring Boot 3.4 + Java 21",
        [
            ("文档版本", "V1.1（实现与验收版）"),
            ("编制日期", "2026 年 11 月 30 日"),
            ("对应代码", "main @ 5621d23"),
            ("适用阶段", "功能验收、技术交接、后续迭代"),
            ("阅读对象", "产品、前端、后端、测试、运维与安全评审"),
        ],
        "本文档描述当前可运行实现，而不是未来完整生产架构；所有“未来”内容均明确标注。",
    )
    compact_toc(ENTRIES)

    # ---------------------------------------------------------------- 文档信息
    K.h1(DOC, "文档信息与阅读说明")
    K.kv(DOC, [
        ("文档名称", "旅迹 Travelog · 技术文档"),
        ("文档版本", "V1.1"),
        ("对应代码", "github.com/fengye345/- · main @ 5621d23"),
        ("编制日期", "2026-11-30"),
        ("文档状态", "与当前代码一致，可作为验收和交接基线"),
        ("关联文档", "《软件需求规格说明书》《接口文档》《OpenAPI 3.1》"),
    ])
    K.h2(DOC, "修订记录")
    table(["版本", "日期", "主要变更"], [
        ["V1.0", "2026-10-24", "初版：架构、技术栈、模块边界与部署方案。"],
        ["V1.1", "2026-11-30", "按当前实现重写；补充注册/引导、空数据规则、景区目录策略、测试与运行方式。"],
    ], [2.4, 3.2, 11.4])
    K.h2(DOC, "阅读约定")
    bullets([
        "**当前实现**：代码中已经存在、可以运行和验证的能力。",
        "**未来设计**：为了生产化预留、当前未实现的能力，均以“未来/建议”标注。",
        "**空数据**：新注册账号不预置任何个人历史；空状态是产品行为，不是数据缺失。",
        "接口字段以 `travel-docs/openapi.yaml` 为准；本文档用于解释设计，不替代 OpenAPI 契约。",
    ])
    callout("一句话概括", "前端是一个本地优先的 React PWA/Android 壳；后端是契约完整的 Spring Boot 内存实现；两者通过统一 REST 适配层解耦。新账号从空白开始，系统只提供城市/景区目录，不伪造用户历史。")

    # ---------------------------------------------------------------- 1
    h1("1 项目概览")
    h2("1.1 背景与目标")
    p("旅迹 Travelog 是一款以“到达”为起点的旅行记录 App。它不是行程预订工具，而是把用户真实到达过的城市、停留、照片与片段，整理成可回看的城市卡和回忆盒；在用户主动开启共享时，才进入同城匹配与组队。")
    p("项目目标可以拆成四句话：")
    bullets([
        "**记录真实到达**：城市是点亮单位，景区/商圈只是城市内部地点，不把“路过”当成到访。",
        "**降低记录成本**：注册后选一座城市即可开始；回忆盒支持空白创建，不强迫用户先整理相册。",
        "**让内容可信**：系统推荐只收录真实、有当地特色的地点；没有可靠目录就不推荐，评论只在真实发布后出现。",
        "**保护隐私**：精确位置不对外展示；公共副本与私密原件分离；新账号默认空数据。",
    ])
    h2("1.2 交付范围")
    table(["层级", "当前交付", "状态"], [
        ["Web 客户端", "React 19 + TypeScript + Vite 6，移动端 PWA，390–430px 手机视口", "可运行"],
        ["Android 壳", "Capacitor 7、Kotlin 插件、Gradle 工程；未在本机编译 APK", "工程已同步"],
        ["后端 API", "Spring Boot 3.4.5 + Java 21，内存 DataStore，80+ REST 操作", "5 个集成测试通过"],
        ["接口契约", "OpenAPI 3.1、统一信封、错误码、示例请求", "已交付"],
        ["文档", "技术文档、SRS、接口文档、本技术文档", "已交付"],
    ], [3.0, 10.4, 3.6])
    h2("1.3 当前实现状态")
    table(["检查项", "结果", "说明"], [
        ["前端类型检查", "通过", "`tsc --noEmit` 无错误"],
        ["前端测试", "17 passed", "城市搜索 5、城市匹配 4、景区目录 4、注册状态 4"],
        ["前端构建", "通过", "`tsc -b && vite build` 成功"],
        ["后端测试", "5 passed", "登录、城市搜索、401、发布、自投票 403"],
        ["Android", "已同步", "`cap sync android` 成功；APK 未编译"],
        ["代码基线", "main @ 5621d23", "已推送到 GitHub"],
    ], [3.2, 3.0, 10.8])
    h2("1.4 关键设计原则")
    bullets([
        "**空数据优先**：新账号的城市、到访、收藏、行程、回忆盒、发布、消息、大厅、队伍均为空；每个页面独立空状态。",
        "**契约优先**：接口先写 OpenAPI，再实现 Controller/Service；前端用 `src/api` 隔离数据来源。",
        "**本地优先**：Web 端先用 localStorage 持久化登录态与选择，后端不可用时仍可演示完整交互。",
        "**隐私优先**：精确坐标不进入公共副本；分享链接可撤销；注销有冷静期。",
        "**可替换**：内存 DataStore、mock API、Picsum 图片都是可替换实现，不进入领域模型。",
    ])
    h2("1.5 术语")
    table(["术语", "含义"], [
        ["点亮", "用户真实到达城市并满足条件，或主动手动补录后，城市在地图上变为已点亮。"],
        ["到访 Visit", "一次连续停留记录；同城 24 小时内只生成一条。"],
        ["回忆盒 MemoryBox", "一次旅行的私密素材集合，可空白创建，再添加照片、文字和模板。"],
        ["公共副本", "从私密内容显式发布到公共区域的独立副本，权限与生命周期独立。"],
        ["共享会话", "用户在已点亮城市内开启的 24 小时临时社交状态。"],
        ["系统推荐", "经过策展、带真实地名与公开资料的城市景区目录；不是用户历史。"],
    ], [3.4, 13.6])

    # ---------------------------------------------------------------- 2
    h1("2 总体架构")
    h2("2.1 逻辑架构")
    p("系统目前由三部分组成：客户端（Web/Android）、前端运行时（路由、状态、数据适配）和服务端（Spring Boot + 内存存储）。下图是当前实际实现，不是理论上的微服务架构。")
    K.img(DOC, os.path.join(ASSETS, "full-architecture.png"), 16.4, "图 2-1 当前实现架构：实线为已实现，虚线为演进方向")
    p("前端不直接依赖后端即可运行：`src/api/index.ts` 是一个带延时的本地适配层，内部调用 Zustand action；切换真实后端时保留方法签名，把实现替换为 `fetch` 即可。")
    h2("2.2 运行时拓扑")
    table(["组件", "开发地址/位置", "职责"], [
        ["Vite Dev Server", "http://127.0.0.1:5173", "React 页面、HMR、静态资源与省级 GeoJSON"],
        ["Spring Boot", "http://localhost:8080/api/v1", "认证、城市、回忆、共享、内容、AI、后台"],
        ["localStorage", "浏览器本机", "登录态、资料、城市/点亮/相册选择、回忆盒等"],
        ["Android WebView", "Capacitor 容器", "复用 Web 构建产物，桥接定位/相册/推送"],
        ["内存 DataStore", "后端进程内", "默认空；重启即清空；仅测试/演示显式开启种子"],
    ], [4.2, 5.6, 7.2])
    h2("2.3 技术选型")
    table(["层", "选型", "理由与边界"], [
        ["前端框架", "React 19 + TypeScript 5.8", "组件化、类型安全；React 19 与现有依赖兼容。"],
        ["构建", "Vite 6", "开发启动快、按需加载省级 GeoJSON；生产输出静态文件。"],
        ["路由", "React Router 7", "HashRouter 适配 Capacitor WebView 与静态托管。"],
        ["状态", "Zustand 5 + persist", "轻量、无 Provider 嵌套；localStorage 持久化简单可控。"],
        ["客户端壳", "Capacitor 7 + Kotlin", "复用 Web 代码，原生插件补足定位/相册/推送。"],
        ["后端", "Spring Boot 3.4.5 + Java 21", "成熟 REST 生态；内存实现便于契约评审。"],
        ["认证", "JWT HS256", "access 2 小时、refresh 30 天；演示环境固定验证码。"],
        ["文档", "OpenAPI 3.1", "前后端并行开发与类型生成的单一事实源。"],
    ], [3.0, 6.0, 8.0])
    h2("2.4 模块边界")
    table(["模块", "前端", "后端"], [
        ["认证/资料", "Onboarding、Me", "AuthController / AuthService"],
        ["地图/城市", "MapScreen、ProvinceMap、CitySearch", "CityController / CityService"],
        ["回忆盒", "MemoryScreen、MemoryDetail", "MemoryController / MemoryService"],
        ["共享/组队", "ShareScreen、TeamScreen", "ShareController / TeamController"],
        ["发现/景区", "DiscoverScreen、RecommendScreen", "PostController / ContentController"],
        ["AI", "AiSheet", "AiController / AiService"],
        ["后台", "—（未接前端）", "AdminController / AdminService"],
    ], [4.0, 6.8, 6.2])
    h2("2.5 关键数据流")
    p("**注册到地图**：手机号注册 → 资料写入 `user` 与 `auth` → 选择城市（可跳过）→ 点亮/不点亮 → 相册（可跳过）→ 定位授权 → 首城卡片 → 地图。整个过程写入同一个 persisted store，因此关闭浏览器后可以从对应步骤继续。")
    p("**发布到发现**：回忆盒/现场内容 → `api.posts.publish` → `addPost` 写入本机 `posts` → 发现页按类型/Tab 过滤 → 用户可点赞、收藏、投票。当前没有服务端审核，发布提示明确写“本机演示数据”。")
    p("**共享到组队**：已点亮城市 + 注册/成年人条件 → 开启 24h 共享 → 大厅（默认为空）→ 双向喜欢 → 匹配 → 队伍与聊天。大厅为空时显示空状态，不注入演示用户。")
    h2("2.6 非功能设计")
    table(["维度", "当前措施", "生产化建议"], [
        ["性能", "省级 GeoJSON 懒加载；本地持久化避免重复请求；Vite 代码分割", "CDN、图片压缩、接口缓存"],
        ["可用性", "后端不可用时前端 mock 可独立运行", "健康检查、降级开关、离线缓存"],
        ["一致性", "统一 API 信封与错误码；前端单一 store", "Outbox + 幂等键 + 重试"],
        ["隐私", "位置仅城市级展示；公共副本去 EXIF；分享可撤销", "字段级加密、审计日志"],
        ["可维护性", "api 适配层、领域模块、类型集中", "模块化单体拆分、契约测试"],
    ], [3.0, 8.4, 5.6])

    h2("2.7 架构边界与取舍")
    p("当前架构刻意保持“可运行、可替换、可验收”，不把未来生产组件画进已实现范围。下面这些边界需要在评审时明确，避免把演示实现误当成生产方案。")
    table(["边界", "当前选择", "原因"], [
        ["服务拆分", "单体 + 模块边界，不引入微服务/K8s", "6–8 人团队首版交付优先；模块边界与事件接口为后续拆分留口。"],
        ["数据存储", "内存 DataStore，不接 PostgreSQL/PostGIS", "契约与页面联调优先；重启清空是已知限制，不是数据层设计。"],
        ["内容来源", "城市/景区目录 + 用户本机内容，不做抓取", "避免版权、时效与假数据；真实接入需审核与来源标注。"],
        ["AI", "本地边界说明，不接模型/RAG", "没有实时数据时不编造；接入后再补来源、更新时间和质量评估。"],
        ["媒体", "相册只在本机预览，不传对象存储", "没有上传/审核/生命周期前，不伪造“已上传”。"],
        ["安全", "JWT + 固定演示码，仅本地", "生产需短信、令牌轮换、风控、密钥管理与审计。"],
    ], [3.2, 6.2, 7.6])
    bullets([
        "**不把 mock 当生产**：`src/api` 的本地实现可以替换为 HTTP，但接口契约、错误码与幂等语义必须先补齐。",
        "**不用演示数据填空白**：空状态是产品行为；需要种子时只用 `travelog.seed-demo=true` 的显式测试/演示模式。",
        "**不把规划写成已实现**：本文档和 README 对“未来”内容单独标注，避免验收误判。",
    ])

    # ---------------------------------------------------------------- 3
    h1("3 前端设计")
    h2("3.1 技术栈与目录")
    table(["项", "版本/说明"], [
        ["React / React DOM", "19.1"],
        ["TypeScript", "5.8"],
        ["Vite", "6.3"],
        ["React Router", "7.8"],
        ["Zustand", "5.0（persist）"],
        ["Capacitor", "7.4（Android）"],
        ["测试", "Vitest 3.2，17 个用例"],
    ], [5.0, 12.0])
    code("""src/
├─ api/index.ts          # 唯一数据入口；本地 mock，可替换 REST
├─ components/           # Icon / Sheet / Toast / TabBar / ProvinceMap / UI 原子
├─ data/
│  ├─ seed.ts            # 空初始状态 + 城市索引 + CITY_META
│  ├─ geo.ts             # 中国省级地图
│  ├─ provinceGeo.ts     # 省级地级市 GeoJSON 懒加载
│  └─ scenic.ts          # 20 个城市的真实景区目录
├─ lib/                  # 时间、城市搜索、省级城市匹配
├─ native/               # Capacitor 插件 TS 封装
├─ screens/              # 11 个页面/弹层
├─ store/appStore.ts     # Zustand + persist
└─ styles/               # 设计令牌与页面样式""")
    h2("3.2 路由与页面")
    table(["路由", "页面", "关键职责"], [
        ["/map", "MapScreen", "中国地图、省级下钻、城市卡、AI 入口、消息"],
        ["/memory", "MemoryScreen", "回忆盒列表、筛选、空白创建、回收站"],
        ["/memory/:boxId", "MemoryDetailScreen", "预览/素材/模板、分享链接、删除"],
        ["/share", "ShareScreen", "开启条件、名片预览、同城大厅、匹配"],
        ["/share/team", "TeamScreen", "队伍成员、集合点、聊天、安全中心"],
        ["/discover", "DiscoverScreen", "推荐/避坑、此刻/今日/经验/文化/问答、发布"],
        ["/recommend/:adcode", "RecommendScreen", "系统景区目录、无推荐空状态、评论空状态"],
        ["/me", "MeScreen", "资料、统计、隐私开关、数据管理、注销"],
        ["弹层", "Onboarding / AiSheet / CitySearch", "注册引导、AI 问答、城市搜索"],
    ], [4.2, 5.0, 7.8])
    h2("3.3 状态管理与持久化")
    p("全局状态集中在 `useAppStore`。初始化使用 `SEED`，但 `SEED` 的用户记录全部为空；持久化 key 为 **`travelog.app.v2`**，版本 1。")
    table(["状态域", "主要字段", "持久化"], [
        ["auth", "phone、provider、profileComplete、city/light/album 选择", "是"],
        ["user", "昵称、头像色、年龄、常住城市、简介、偏好、注册时间", "是"],
        ["cities / currentCity", "已点亮城市记录、当前城市", "是"],
        ["boxes / recycle", "回忆盒与回收站", "是"],
        ["posts / qas", "发布与问答", "是"],
        ["share / hall / team", "共享会话、同城大厅、队伍", "是"],
        ["ai / notifications / metrics", "额度、消息、引导指标", "是"],
    ], [4.2, 10.0, 2.8])
    callout("为什么升到 v2", "旧版本 `travelog.app.v1` 曾包含演示用户、回忆和发布数据。新版本改用 `travelog.app.v2`，旧数据不会被读取；用户首次打开会重新注册，从空账号开始。这是刻意的迁移，不是数据丢失。")
    h2("3.4 注册与首次进入")
    p("引导分为欢迎、资料、城市、点亮决定、相册、定位授权、首城卡片七个阶段。城市/点亮/相册均可跳过；所有分支最终进入地图，但只有选择“点亮”才写入第一座城市。")
    K.img(DOC, os.path.join(ASSETS, "full-onboarding.png"), 16.4, "图 3-1 注册与首次进入状态机")
    table(["步骤", "必填/可选", "写入状态", "关闭后恢复"], [
        ["欢迎", "手机号 + 验证码 + 协议", "auth.profileComplete=false", "欢迎"],
        ["资料", "昵称、年龄、城市、偏好", "user + profileComplete", "资料"],
        ["选城市", "可选“暂不选择”", "auth.city（对象或 null）", "城市"],
        ["点亮决定", "点亮 / 暂不点亮", "auth.light=LIGHT/SKIP", "点亮"],
        ["相册", "上传预览 / 暂不上传", "auth.album + albumCount", "相册"],
        ["定位授权", "允许 / 暂不开启", "onboarded=false（等待进入）", "权限"],
        ["首城卡片", "仅点亮出现", "cities + currentCity", "权限/进入"],
    ], [3.0, 5.6, 5.6, 3.0])
    p("**相册只做本机预览**：不会上传原图，也不会自动生成回忆盒；进入后由用户在回忆盒中主动添加。这样既保留引导体验，又不伪造“已上传”的结果。")
    h2("3.5 空数据规则")
    p("这是本项目当前的强制规则，也写在根目录 `AGENTS.md` 中。新注册账号不能看到任何演示用户、占位记录、预置评论或假统计。")
    table(["页面", "新账号表现", "空状态入口"], [
        ["地图", "0 座城市、0% 省级完成度、当前城市未点亮", "手动点亮 / 搜索城市"],
        ["回忆", "0 个盒子、0 张照片", "创建第一个回忆盒"],
        ["发现", "所有 Tab 为 0", "发布第一条 / 去城市搜索"],
        ["共享", "大厅 0 人；条件按真实状态显示", "先点亮城市"],
        ["我的", "0 城市、0 回忆盒、0 到访、黑名单 0", "搜索或从地图点亮"],
        ["AI", "无对话，明确“未接入实时数据”", "提问后返回边界说明"],
        ["景区推荐", "有目录则展示；无目录显示“系统暂无推荐”", "去发现页看用户推荐"],
    ], [3.2, 8.2, 5.6])
    h2("3.6 地图与省级下钻")
    p("中国地图使用本地省级 GeoJSON，点击省份进入地级市地图；省级数据按需 `fetch`，不进入初始 bundle。城市点击后进入 `/recommend/:adcode`。")
    bullets([
        "33 个省级单位的地级市数据在 `public/geo/provinces/{adcode}.json`，约 640KB。",
        "省级地图只显示地级市，不显示区县；直辖市/台湾回退为单城市轮廓。",
        "地级市名称经 `matchProvinceCity` / `canonicalCityKey` 归一化（如“杭州市”→“杭州”）。",
        "当前城市面板在未点亮时显示 0 次到访、0 个定位点、定位精度“—”，不伪造 4 次/11 天。",
    ])
    h2("3.7 景区推荐与发现联动")
    p("景区推荐不是无限生成的：只有 20 个有可靠目录的城市会返回系统推荐；其余城市返回空数组，页面显示“系统暂无推荐”。")
    bullets([
        "**只收录真实地点**：西湖、灵隐寺、苏州博物馆、斗南花市、太平老街等；真实博物馆、老街、古镇、特色市场可以收录。",
        "**禁止模板**：不再生成“XX老城 / XX博物馆 / XX滨水公园 / XX本地菜市场”。",
        "**评论默认空**：`reviewsForCity` 返回 `[]`，不自动生成作者和评论；发现页显示空状态。",
        "**不配无关图片**：系统推荐不再使用与城市不匹配的占位照片，改用景点名与目录信息排版。",
        "**后续晋升**：等真实用户推荐积累后，再进入系统推荐；当前没有伪造自动晋升流程。",
    ])
    h2("3.8 设计系统与可访问性")
    p("视觉采用暖纸、玉绿、陶土与金色：背景 `#F5F2EA`，主色 `#1B6653`，强调 `#D8B96F`，正文近黑 `#1A1F1C`。中文标题使用衬线字体，正文使用系统无衬线，移动端优先。")
    bullets([
        "正文最小 9–10.5px（移动端 CSS），主要按钮高度 ≥ 40px。",
        "所有图标按钮带 `aria-label`；弹层使用 `Sheet` 统一焦点与关闭行为。",
        "空状态使用同一套 `.empty` / `.rec-empty` / `.rec-no-spots` 模式，文案给出下一步。",
        "动画遵循 `prefers-reduced-motion`（全局样式）；`?qa=1` 可冻结动画用于截图。",
    ])

    # ---------------------------------------------------------------- 4
    h1("4 后端设计")
    h2("4.1 技术栈与启动")
    table(["项", "说明"], [
        ["语言/框架", "Java 21 + Spring Boot 3.4.5"],
        ["构建", "Maven 3.9+"],
        [" API 前缀", "/api/v1"],
        ["认证", "JWT HS256；access 2h / refresh 30d"],
        ["存储", "进程内 ConcurrentHashMap（无外部数据库）"],
        ["测试", "SpringBootTest + TestRestTemplate，5 个集成测试"],
    ], [5.0, 12.0])
    h2("4.2 分层与模块")
    table(["层/模块", "代表类", "职责"], [
        ["Web", "AuthController、CityController、MemoryController、PostController…", "路由、参数校验、统一信封"],
        ["Service", "AuthService、CityService、MemoryService、ShareService、ContentService…", "业务规则、权限、状态迁移"],
        ["Store", "DataStore", "内存 Map、种子开关、ID 生成"],
        ["Model", "Models.java", "领域实体与 DTO"],
        ["Common", "ApiResponse、ApiException、TraceIdFilter", "信封、错误码、traceId"],
    ], [3.4, 7.4, 6.2])
    h2("4.3 认证与权限")
    p("短信登录使用固定演示码 `123456`；登录成功后返回 access/refresh token。受保护接口要求 `Authorization: Bearer <token>`，缺失或过期返回 401 与稳定错误码。")
    p("生产化建议：接入真实短信服务、令牌轮换与撤销列表、设备指纹、风控与限流；不要把固定验证码带入生产。")
    h2("4.4 默认空数据与种子模式")
    p("`DataStore` 构造时始终加载城市目录；只有 `travelog.seed-demo=true` 才加载演示用户、到访、回忆、发布、社交、通知和后台样例。默认 `false`。")
    code("""# 默认空数据（验收/生产演练）
java -jar target/travelog-server-1.0.0.jar

# 仅接口契约演示时显式开启
java -jar target/travelog-server-1.0.0.jar --travelog.seed-demo=true""")
    callout("默认账号", "默认不开种子时，手机号 13800000000 首次登录会创建空白账号：昵称为“旅行者0000”，简介为空，回忆盒与通知均为 0。开启种子后才出现既有演示用户与数据。", "warn")
    h2("4.5 业务模块")
    table(["模块", "核心能力"], [
        ["认证", "发送验证码、短信/微信/Apple 登录、刷新、退出"],
        ["我的", "资料、设置、实名状态、设备、收藏、通知、黑名单、举报"],
        ["城市/到访", "城市搜索、省级完成度、定位上报、自动点亮、手动补录、到访记录"],
        ["回忆盒", "创建/修改/删除/恢复、素材增删、模板、导出、分享链接"],
        ["共享/组队", "开启/关闭共享、大厅、喜欢、匹配、队伍、审批、消息、集合点"],
        ["公共内容", "此刻/今日/经验、发布、投票、点赞、收藏、评论、举报"],
        ["文化/问答", "文化卡、问题、回答"],
        ["AI/后台", "会话、提问、反馈、额度；审核、举报、用户、城市、开关、指标"],
    ], [4.0, 13.0])
    h2("4.6 API 统一约定")
    bullets([
        "响应信封：`{code, message, data, traceId}`；失败时 `code` 为字符串错误码，HTTP 状态同步。",
        "分页：`{items, page, size, total, hasMore}`，page 从 1 开始。",
        "公开接口：健康检查、城市列表/详情、帖子 GET、文化卡、问答 GET、分享链接 GET、`/photos/**`。",
        "CORS 放行 localhost、127.0.0.1、capacitor://localhost、https://localhost。",
    ])
    h2("4.7 主要接口")
    table(["模块", "示例路径", "说明"], [
        ["认证", "POST /auth/sessions/sms", "手机号 + 验证码登录"],
        ["城市", "GET /cities?q=da&size=10", "中文/拼音/省份搜索"],
        ["到访", "POST /location/points", "批量定位点；满足条件自动点亮"],
        ["回忆", "POST /memory-boxes", "创建空白/素材回忆盒"],
        ["发布", "POST /posts", "此刻/今日/经验发布"],
        ["共享", "POST /share/sessions", "开启 24h 共享"],
        ["组队", "POST /teams", "创建队伍"],
        ["AI", "POST /ai/conversations/{id}/messages", "提问与反馈"],
    ], [3.0, 9.4, 4.6])
    p("完整路径、字段与错误码见 `travel-docs/03-接口文档.docx` 与 `openapi.yaml`；本文档不复制全部 80+ 操作。")
    h2("4.8 测试")
    p("后端 5 个集成测试在显式开启 `travelog.seed-demo=true` 的测试上下文中运行，覆盖登录与资料、拼音城市搜索、401、发布、自投票 403。默认运行不依赖这些种子。")

    # ---------------------------------------------------------------- 5
    h1("5 数据模型")
    h2("5.1 前端核心类型")
    code("""interface AuthState {
  phone: string;
  provider: 'PHONE' | 'WECHAT' | 'APPLE' | 'DEMO';
  registeredAt: number;
  profileComplete: boolean;
  city?: { name: string; province: string } | null;
  light?: 'LIGHT' | 'SKIP';
  album?: 'UPLOAD' | 'SKIP';
  albumCount?: number;
}

interface AppData {
  version: number;
  onboarded: boolean;
  user: User;
  auth?: AuthState;
  currentCity: string;
  cities: Record<string, CityRecord>;
  boxes: MemoryBox[];
  posts: Post[];
  qas: Qa[];
  hall: HallUser[];
  team: Team;
  share: ShareState;
  ai: AiState;
  notifications: NotificationItem[];
  recycle: RecycleItem[];
}""")
    h2("5.2 关键实体")
    table(["实体", "关键字段", "说明"], [
        ["User", "name、initial、hue、age、city、bio、tags、verified、adult、joined、phone", "注册资料；手机号脱敏"],
        ["CityRecord", "province、first、visits、days、lit、last、manual、adcode", "城市点亮与到访统计"],
        ["MemoryBox", "title、city、range、cover、photos、count、status、template、privacy、days", "cover 可为空，支持空白盒"],
        ["Post", "type、author、place、area、text、img、valid、likes、mine、status", "公共内容；图片可为 null"],
        ["ShareSession", "active、expiresAt、likes、matchId", "24h 同城共享"],
        ["Team", "name、city、members、meeting、messages、joined", "空队伍 id='' 表示未加入"],
        ["ScenicSpot", "adcode、name、category、duration、ticket、hours、distance、tags、reason、tip", "系统目录，rating/reviewCount 固定 0"],
    ], [3.0, 9.8, 4.2])
    h2("5.3 localStorage 结构")
    p("持久化由 Zustand persist 写入 `travelog.app.v2`。下面是新账号的简化结构；实际字段以 `AppData` 为准。")
    code("""{
  "state": {
    "version": 1,
    "onboarded": true,
    "auth": {
      "phone": "138****0000",
      "profileComplete": true,
      "city": null,
      "light": "SKIP",
      "album": "SKIP"
    },
    "user": { "name": "旅行者0000", "city": "杭州", "tags": [] },
    "cities": {},
    "boxes": [], "posts": [], "qas": [], "hall": [],
    "team": { "id": "", "members": [], "messages": [] },
    "notifications": [], "recycle": []
  },
  "version": 1
}""")
    h2("5.4 状态机")
    table(["对象", "状态", "迁移"], [
        ["城市", "未点亮 → 已点亮", "手动点亮/自动点亮；已点亮不重复"],
        ["回忆盒", "draft → done → 回收站", "创建/完成/删除/恢复"],
        ["发布", "PUBLISHED → 过期/删除", "按类型 TTL；公共副本独立"],
        ["共享", "inactive → active → ended", "开启 24h；关闭/离开城市暂停"],
        ["队伍", "空 → 已加入 → 解散", "匹配后创建；成员审批"],
    ], [3.4, 5.8, 7.8])
    h2("5.5 数据迁移")
    p("v1 → v2 采用“换 key、不迁移”策略：旧版本演示数据不再读取，避免把演示用户带进新账号。对真实生产系统，应改为带版本号的显式迁移和回滚方案。")

    # ---------------------------------------------------------------- 6
    h1("6 核心业务流程")
    h2("6.1 注册与首次进入")
    K.numbers(DOC, [
        "输入 11 位手机号，点击获取验证码；演示码固定 `123456`，60 秒倒计时。",
        "勾选协议后登录；`beginRegistration` 脱敏手机号、清空昵称/简介/标签，写入 `auth`。",
        "填写昵称（2–12 字）、年龄（18–80）、常住城市、简介（≤60 字）和至少 1 个偏好。",
        "选择首座城市或“暂不选择”；选城市后确认“点亮/暂不点亮”。",
        "若点亮，选择“上传相册/暂不上传”；相册只在本机预览。",
        "定位授权；允许/仅使用期间/暂不开启都不阻塞。",
        "若点亮，出现首城卡片；`lightUp` 写入 1 次到访/1 天/今天，进入地图。",
        "若跳过，直接进入地图；`currentCity` 为资料中的城市，但未点亮，统计为 0。",
    ])
    h2("6.2 城市点亮")
    p("**自动路径**：定位点批量上报 → 服务端判断 30 分钟 + 2 个点 + 精度 ≤200m → 生成 Visit 并点亮；同城 24h 去重。")
    p("**手动路径**：地图城市面板/城市搜索 → `addManualCity` → 立即写入 1 次到访、1 天、当天日期，标记 `manual=true`；不再显示“待审核”这种未实现的假状态。")
    p("**已点亮**：再次点亮不会重复创建记录；切换到该城市只更新 `currentCity`。")
    h2("6.3 回忆盒")
    K.numbers(DOC, [
        "回忆页点击“创建第一个回忆盒”或右上角 +。",
        "`createBox` 创建空盒：cover=''、photos=[]、count=0、status=draft、days=[]。",
        "进入详情后从素材页添加照片/视频；封面为空时显示占位图。",
        "模板切换只改变排版，不改变素材；分享链接可设置 7/30 天并撤销。",
        "删除进入 30 天回收站；恢复或彻底删除。",
    ])
    h2("6.4 发布与发现")
    p("发布面板默认不预选现场/地点：类型为“今日推荐”，地点为当前城市，`onSite=false`，图片为空。用户必须自己填写内容；发布后写入本机 posts，并提示“未上传服务器”。")
    p("发现页按推荐/避坑/此刻/今日/经验/文化/问答分 Tab；评论与景区评价默认空，只有真实发布后才出现。")
    h2("6.5 共享与组队")
    p("开启条件为：当前城市已点亮、手机号与成年人确认、年满 18。未满足时按钮进入“先点亮城市”；大厅默认 0 人，不填充演示用户。匹配需要双方喜欢，匹配后创建队伍。")
    h2("6.6 AI 边界")
    p("当前 AI 是本地规则适配层，不接天气/客流/营业数据。对任何问题都返回统一边界说明，不生成虚构路线、餐厅或人流判断；每日额度为 10 次，计数是真实用户操作。")
    callout("明确不做的事", "不用假 AI 回答填充页面；不伪造“已联网”“已读取现场”的状态；接入真实数据后再给出具体地点、时间和来源。", "warn")

    # ---------------------------------------------------------------- 7
    h1("7 接口设计")
    h2("7.1 地址与认证")
    code("""Base URL: http://localhost:8080/api/v1
Authorization: Bearer <accessToken>
Content-Type: application/json

# 登录
POST /auth/sessions/sms
{"phone":"13800000000","code":"123456"}""")
    h2("7.2 认证示例")
    code("""curl -s http://localhost:8080/api/v1/health

TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/sessions/sms \\
  -H 'Content-Type: application/json' \\
  -d '{"phone":"13800000000","code":"123456"}' | jq -r '.data.accessToken')

curl -s http://localhost:8080/api/v1/me -H "Authorization: Bearer $TOKEN\"""")
    h2("7.3 响应与错误")
    code("""{
  "code": 0,
  "message": "ok",
  "data": { },
  "traceId": "b1f0..."
}""")
    table(["HTTP", "错误码示例", "含义"], [
        ["400", "COMMON_400_01", "参数格式错误"],
        ["401", "AUTH_401_01", "缺少或无效令牌"],
        ["403", "POST_403_03", "不能给自己的内容投票"],
        ["404", "MEMORY_404_01", "资源不存在"],
        ["409", "AUTH_409_01", "状态冲突/重复操作"],
        ["422", "AUTH_422_01", "手机号格式不正确"],
        ["429", "AI_429_01", "AI 额度用尽"],
        ["500", "COMMON_500_01", "服务端错误"],
    ], [2.6, 6.0, 8.4])
    h2("7.4 契约与联调")
    p("`travel-docs/openapi.yaml` 是机器可读契约，包含路径、请求/响应 schema 与示例；`03-接口文档.docx` 是面向联调的可读版本。前端 `src/api` 的方法签名与错误码保持一致，替换为真实 HTTP 时不需要改页面。")

    # ---------------------------------------------------------------- 8
    h1("8 地图与景区数据")
    h2("8.1 地图数据")
    table(["数据", "来源/位置", "说明"], [
        ["中国省级", "src/data/geo.ts", "本地 GeoJSON，Albers 投影"],
        ["省级地级市", "public/geo/provinces/*.json", "33 个省级单位，约 640KB，按需 fetch"],
        ["生成脚本", "scripts/generate-province-geo.py", "阿里云 DataV areas_v3，投影/简化/过滤"],
        ["匹配", "src/lib/cityMatch.ts", "adcode/全名/简称/自治州前缀"],
    ], [4.0, 7.0, 6.0])
    h2("8.2 景区目录策略")
    p("这是 V1.1 的重要变化：系统推荐从“每个城市硬凑 4 个”改为“只推荐真实、有当地特色的地点”。")
    bullets([
        "20 个城市有可靠目录（杭州、上海、成都、大理、厦门、北京、苏州、西安、重庆、青岛、广州、昆明、丽江、三亚、敦煌、拉萨、张家界、黄山、泉州、长沙）。",
        "没有目录的城市返回空数组，页面显示“系统暂无推荐”，不生成兜底景点。",
        "真实存在的博物馆、老街、古镇、特色市场可以收录，例如苏州博物馆、大理古城、喜洲古镇、昆明斗南花市、长沙太平老街。",
        "禁止“XX老城 / XX博物馆 / XX滨水公园 / XX本地菜市场”这类模板；也不使用与城市不匹配的占位照片。",
        "评论由用户产生，默认 0 条；不预置作者、点赞和“刚回来”的假评论。",
    ])
    h2("8.3 后续用户推荐晋升")
    p("目标流程是：用户发布真实推荐/避坑 → 内容审核与可信度累积 → 达到阈值后进入系统目录 → 定期复核与下架。当前代码只实现了“没有目录就不推荐”和“评论为空”，没有伪造自动晋升；这部分需要后端推荐服务、审核策略与运营后台。")

    # ---------------------------------------------------------------- 9
    h1("9 构建、运行与测试")
    h2("9.1 环境要求")
    table(["项", "要求"], [
        ["Node.js", "20+"],
        ["包管理器", "pnpm 9+（或 npm）"],
        ["JDK", "21（后端）"],
        ["Maven", "3.9+"],
        ["Android", "Android Studio / SDK 35（构建 APK 时需要）"],
    ], [5.0, 12.0])
    h2("9.2 前端")
    code("""cd travelog-app
pnpm install
pnpm dev            # http://127.0.0.1:5173
pnpm test           # Vitest，17 个用例
pnpm build          # tsc -b && vite build
pnpm preview        # 预览 dist""")
    h2("9.3 后端")
    code("""cd travelog-server
mvn test
mvn -DskipTests package
java -jar target/travelog-server-1.0.0.jar
# 仅契约演示时：
java -jar target/travelog-server-1.0.0.jar --travelog.seed-demo=true""")
    h2("9.4 测试矩阵")
    table(["层级", "用例数", "覆盖"], [
        ["城市搜索", "5", "拼音前缀、省份、精确名称、无结果、64 城索引"],
        ["省级匹配", "4", "全名/简称、自治州前缀、adcode、未点亮"],
        ["景区目录", "4", "精选城市、未收录城市无推荐、评论为空、adcode 映射"],
        ["注册状态", "4", "账号创建、资料完成、持久化、退出登录"],
        ["前端合计", "17", "全部通过"],
        ["后端集成", "5", "登录、搜索、401、发布、自投票 403"],
    ], [3.6, 3.0, 10.4])
    h2("9.5 Android")
    code("""cd travelog-app
pnpm build
npx cap sync android
npx cap open android
# 或
cd android && gradlew.bat assembleDebug""")
    p("当前开发机未安装 Android SDK，APK 未在本机编译验证；Android 工程、Manifest、Gradle 与 Kotlin 插件已按 Capacitor 7 规范生成。")
    h2("9.6 部署建议")
    bullets([
        "Web：`vite build` 输出 `dist/`，由 Nginx/OSS/CDN 托管；HashRouter 不需要额外的 history 回退。",
        "API：Spring Boot 前置 Nginx/网关，开启 HTTPS、限流、traceId 透传与健康检查。",
        "配置：前端 `VITE_API_BASE_URL`；后端 JWT secret、数据库、对象存储、短信与推送凭据使用环境变量，不提交仓库。",
        "数据：当前内存 DataStore 只适合演示/测试；生产替换 PostgreSQL + PostGIS、Redis、对象存储。",
    ])
    h2("9.7 常见问题")
    table(["现象", "处理"], [
        ["Vite 修改后页面不更新", "OneDrive 同步目录下 watcher 可能漏事件，重启 `pnpm dev --force`。"],
        ["省级地图 404", "检查 `public/geo/provinces/{adcode}.json`；首次打开省份需要网络。"],
        ["后端登录后仍空数据", "默认就是空数据；需要演示种子时加 `--travelog.seed-demo=true`。"],
        ["旧账号看到旧演示数据", "新版使用 `travelog.app.v2`，旧 v1 不会被读取；清除站点数据或重新注册。"],
        ["Android 构建失败", "确认 JDK 21、SDK 35，并先执行 `npx cap sync android`。"],
    ], [5.5, 11.5])

    # ---------------------------------------------------------------- 10
    h1("10 安全、隐私与合规")
    h2("10.1 认证与传输")
    bullets([
        "演示验证码固定 `123456`，仅限本地；生产必须接入短信服务、频率限制与风控。",
        "JWT 使用 HS256；生产应使用强随机密钥、短期 access + 刷新轮换、撤销列表。",
        "所有生产请求走 HTTPS；CORS 只放行明确域名。",
    ])
    h2("10.2 位置与隐私")
    bullets([
        "原始定位点保留 7 天后降为城市级；公共城市卡不展示精确到访点、同行人和原始轨迹。",
        "共享首版只按城市级，不展示距离/坐标；匹配前不能私信。",
        "相册引导只在本机预览，不上传原图；真实上传需用户明确授权与对象存储预签名。",
    ])
    h2("10.3 公共副本与删除")
    p("私密回忆盒与公共副本是两套权限：发布生成独立副本；删除原盒不自动删除已发布内容；分享链接可撤销，已下载文件无法追回。注销账号有 7 天冷静期，公共内容去标识化，依法保留的内容除外。")
    h2("10.4 内容与 AI")
    p("发布内容需要审核队列、举报与拉黑；当前前端提示“本机演示数据”，未伪造审核通过。AI 不编造实时信息，接入真实数据后必须携带来源与更新时间。")
    h2("10.5 配置与密钥")
    p("仓库不提交 `.env`、JWT secret、数据库密码、对象存储密钥和短信凭证。示例配置只保留占位符；CI 使用 Secret 注入。")

    # ---------------------------------------------------------------- 11
    h1("11 已知限制与后续规划")
    h2("11.1 当前限制")
    table(["限制", "影响", "建议"], [
        ["前端默认 mock API", "离线可演示，但不代表真实多端同步", "替换 `src/api` 为 HTTP + 契约测试"],
        ["后端内存存储", "重启即清空，不能水平扩展", "PostgreSQL/PostGIS + Redis + Outbox"],
        ["无真实图片上传", "相册只预览；回忆盒需手动添加素材", "对象存储预签名 + 媒体处理"],
        ["AI 未接实时数据", "只给边界说明", "接天气/客流/营业数据与 RAG"],
        ["共享大厅为空", "没有真实用户时无匹配", "上线后按城市运营，不注入演示用户"],
        ["Android APK 未编译", "只验证工程与同步", "安装 SDK 35 后 `assembleDebug`"],
        ["用户推荐未自动晋升", "系统目录靠人工策展", "审核 + 阈值 + 运营后台"],
    ], [4.4, 6.8, 5.8])
    h2("11.2 演进路线")
    table(["阶段", "目标", "关键工作"], [
        ["M1 当前", "可运行、可验收的空账号体验", "前端闭环、接口契约、空状态、测试"],
        ["M2", "真实数据与多端", "PostgreSQL、对象存储、真实登录、推送、审核"],
        ["M3", "内容生态", "用户推荐晋升、城市运营、AI 数据源与质量评估"],
        ["M4", "规模化", "可观测性、限流、灰度、成本与合规审计"],
    ], [3.0, 6.0, 8.0])
    h2("11.3 验收清单")
    table(["检查项", "通过标准"], [
        ["新账号", "城市/回忆/发布/消息/大厅/队伍均为 0，页面有空状态"],
        ["注册恢复", "中途关闭后从资料/城市/相册/权限对应步骤继续"],
        ["登录持久化", "关闭浏览器再打开直接进入，无需再次登录"],
        ["景区目录", "有目录城市显示真实条目；无目录显示“系统暂无推荐”"],
        ["评论", "默认 0 条，不出现预置作者/点赞"],
        ["构建", "`tsc`、17 个前端测试、后端 5 个测试、`vite build` 全部通过"],
    ], [4.6, 12.4])

    # ---------------------------------------------------------------- 附录
    h1("附录 A 目录结构")
    code("""travelog-app/
├─ src/
│  ├─ api/index.ts
│  ├─ components/        Icon / Sheet / Toast / TabBar / ProvinceMap
│  ├─ data/              seed / geo / provinceGeo / scenic
│  ├─ lib/               time / citySearch / cityMatch
│  ├─ native/            Capacitor 插件封装
│  ├─ screens/           11 个页面/弹层
│  ├─ store/             appStore + uiStore
│  └─ styles/            app.css + additions.css
├─ public/               photos / geo/provinces / manifest
├─ android/              Capacitor Android 工程
├─ scripts/              省级地图生成
├─ screenshots/          空白状态与引导截图
└─ capacitor.config.json

travelog-server/
├─ src/main/java/cn/travelog/
│  ├─ web/               Controller
│  ├─ service/           Service
│  ├─ store/             DataStore
│  ├─ model/             Models
│  ├─ auth/              JWT / 拦截器
│  └─ common/            信封 / 异常 / traceId
└─ src/test/java/        ApiSmokeTest""")
    h1("附录 B 快速命令")
    code("""# Web
cd travelog-app && pnpm install && pnpm dev
pnpm test
pnpm build

# Backend
cd travelog-server
mvn test
mvn -DskipTests package
java -jar target/travelog-server-1.0.0.jar

# Android
cd travelog-app
pnpm build && npx cap sync android
npx cap open android""")
    K.h1(DOC, "附录 C 术语表")
    table(["术语", "解释"], [
        ["PWA", "可安装的 Web App；本项目以移动端 Web 为主。"],
        ["Capacitor", "把 Web 构建产物装入原生 WebView 的壳。"],
        ["GeoJSON", "地图边界数据格式；省级数据按 adcode 拆分。"],
        ["adcode", "中国行政区划代码；城市推荐路由使用它。"],
        ["JWT", "JSON Web Token；本项目 access 2h/refresh 30d。"],
        ["RAG", "检索增强生成；当前 AI 尚未接入。"],
        ["Outbox", "事务内写事件表、异步投递的可靠性模式；当前未实现。"],
    ], [4.0, 13.0])

    K.save(DOC, OUT)


def convert():
    if os.path.exists(PDF):
        os.remove(PDF)
    r = subprocess.run([NODE, CLI, "convert", "--input", OUT, "--output", PDF],
                       capture_output=True, text=True, encoding="utf-8", errors="replace")
    if r.returncode != 0 or not os.path.exists(PDF):
        raise RuntimeError((r.stderr or r.stdout)[-1200:])
    with open(PDF, "rb") as f:
        if f.read(5) != b"%PDF-":
            raise RuntimeError("output is not a PDF")
    print("converted", PDF, os.path.getsize(PDF))


def norm(s):
    return re.sub(r"\s+", "", s)


def heading_list(docx_path):
    from docx import Document
    doc = Document(docx_path)
    out = []
    for p in doc.paragraphs:
        name = p.style.name if p.style is not None else ""
        if name in ("Heading 1", "Heading 2"):
            text = p.text.strip()
            if text:
                out.append((1 if name == "Heading 1" else 2, text))
    return out


def locate(docx_path, pdf_path):
    heads = heading_list(docx_path)
    pages = [norm(t) for t in pdf_text.extract_pages(pdf_path)]
    entries = []
    for level, text in heads:
        n = norm(text)
        page = 0
        for i, body in enumerate(pages):
            if i < 2:
                continue
            if n and n in body:
                page = i + 1
        if not page:
            for i, body in enumerate(pages):
                if i >= 2 and n[:8] and n[:8] in body:
                    page = i + 1
        entries.append((level, text, page or 0))
    return entries


def main():
    global ENTRIES
    if os.path.exists(TOC_JSON):
        os.remove(TOC_JSON)
    ENTRIES = None
    build()
    convert()
    entries = locate(OUT, PDF)
    with open(TOC_JSON, "w", encoding="utf-8") as f:
        json.dump([{"level": l, "text": t, "page": p} for l, t, p in entries], f, ensure_ascii=False, indent=1)
    ENTRIES = entries
    build()
    convert()
    refined = locate(OUT, PDF)
    ENTRIES = refined
    build()
    convert()
    missing = [t for _, t, p in refined if not p]
    print("headings", len(refined), "missing", missing)


if __name__ == "__main__":
    main()
