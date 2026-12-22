import { useState, useEffect, useRef } from "react";
import Connected from "./live/Connected";
import { createRoot } from "react-dom/client";
import {
  ArrowRight,
  ChevronDown,
  House,
  User,
  Users,
  Folder,
  ClipboardCheck,
  SquareCheck,
  Star,
  ChartNoAxesColumn,
  Activity,
  MessageSquare,
  Bell,
  Search,
  Menu,
  CheckCircle2,
  CircleAlert,
  type LucideIcon,
} from "lucide-react";
import "@fontsource-variable/inter";
import "./shared/style.css";
import {
  AppContext,
  Title,
  Panel,
  Modal,
  Person,
  Stats,
  Table,
  Notice,
  Bar,
  Badge,
  Form,
  useApp,
} from "./shared/ui";
import {
  scenarios,
  people,
  studentIds,
  groupOf,
  isLeader,
  fmt,
  email,
  teamName,
  mssv,
  complete,
  day,
  type Scenario,
  type State,
  type Act,
} from "./shared/domain.ts";
import { seed } from "./shared/demo.ts";
import { transact } from "./shared/store";
import { stage, rate, late } from "./shared/work.ts";
import { ProfilePage } from "./features/uc01profile/ui/Profiles";
import { Registration, Grouping } from "./features/uc02formation/ui/Groups";
import { Topics } from "./features/uc03topic/ui/Topics";
import { Tasks, TaskEditor, Status } from "./features/uc04work/ui/Tasks";
import {
  Approvals,
  Progress,
} from "./features/uc05progress/ui/Progress";
import { Reviews } from "./features/uc06review/ui/Reviews";
import { Grades } from "./features/uc07grades/ui/Grades";
const nav: Record<string, [string, LucideIcon]> = {
  home: ["Tổng quan", House],
  profile: ["Hồ sơ năng lực", User],
  register: ["Đăng ký nhóm", Users],
  topics: ["Đề tài & dự án", Folder],
  tasks: ["Nhiệm vụ", SquareCheck],
  reviews: ["Đánh giá chéo", Star],
  grades: ["Kết quả học phần", ChartNoAxesColumn],
  approve: ["Duyệt hoàn thành", ClipboardCheck],
  progress: ["Tiến độ dự án", Activity],
  appeals: ["Phúc khảo", MessageSquare],
  grouping: ["Phân nhóm", Users],
  profiles: ["Hồ sơ sinh viên", ClipboardCheck],
};
const labels: Record<string, string> = {
  gv: "Giảng viên phụ trách",
  ql: "Quản lý học phần",
};
const demoUsers = ["an", "binh", "gv", "ql"];
const role = (id: string, s: State) =>
  labels[id] || (isLeader(s, id) ? "Nhóm trưởng" : "Sinh viên");
function Logo() {
  return (
    <div className="logo">
      <b>T</b>TeamMatch
    </div>
  );
}
function Login({ login, s }: { login: (id: string) => void; s: State }) {
  const [error, setError] = useState("");
  return (
    <main className="login">
      <div className="panel loginCard">
        <Logo />
        <h1>Đăng nhập</h1>
        <div className="sub">
          Hệ thống hình thành nhóm và điều phối dự án học phần
        </div>
        <Form
          submit={(v) => {
            const id = Object.keys(people).find((id) => email(id) === v.email);
            if (id && v.password === "teammatch") login(id);
            else setError("Chỉ sử dụng tài khoản demo và mật khẩu teammatch.");
          }}
        >
          <label>
            Email trường
            <input
              type="email"
              name="email"
              autoComplete="off"
              defaultValue={email("an")}
              required
            />
          </label>
          <label>
            Mật khẩu
            <input
              type="password"
              name="password"
              autoComplete="off"
              defaultValue="teammatch"
              required
            />
          </label>
          <button className="dark">Đăng nhập</button>
          {error && <small role="alert">{error}</small>}
        </Form>
        <h3>Chế độ demo — vào nhanh theo vai trò</h3>
        <div className="stack">
          {demoUsers.map((id) => (
            <button key={id} className="role" onClick={() => login(id)}>
              <span className="avatar">
                {{ an: "AN", binh: "TB", gv: "LC", ql: "PH" }[id]}
              </span>
              <div>
                {role(id, s)}
                <small>{people[id]}</small>
              </div>
              <ArrowRight />
            </button>
          ))}
        </div>
      </div>
    </main>
  );
}
function links(s: State, user: string): [string, string, string][] {
  const g = groupOf(s, user),
    p = s.projects[g];
  if (user === "gv")
    return [
      ["topics", "Phiếu đăng ký đề tài", "Xem đề xuất và chốt đề tài"],
      ["appeals", "Yêu cầu phúc khảo", "Kiểm tra kết luận và điểm"],
      ["progress", "Theo dõi các nhóm", "Xem nhiệm vụ quá hạn"],
    ];
  if (user === "ql")
    return [
      ["profiles", "Hồ sơ và năng lực", "Kiểm tra dữ liệu còn thiếu"],
      ["grouping", "Phân nhóm & danh sách chờ", "Xem phương án phân nhóm"],
      ["grades", "Báo cáo toàn học phần", "Điểm và tiến độ"],
    ];
  const list: [string, string, string][] = [];
  if (isLeader(s, user) && p)
    list.push([
      "approve",
      p.tasks.filter((t) => stage(t) === 2).length + " nhiệm vụ chờ duyệt",
      "Kiểm tra cập nhật mới nhất",
    ]);
  if (s.locked && g && !s.leaders[g])
    list.push([
      "register",
      "Chọn nhóm trưởng",
      "Ghi nhận lựa chọn chung của nhóm",
    ]);
  if (!complete(s.profiles[user]))
    list.push(["profile", "Hồ sơ còn thiếu", "Bổ sung kỹ năng và kinh nghiệm"]);
  if (p?.summary?.published)
    list.push(["grades", "Đã công bố kết quả", "Xem điểm và phúc khảo"]);
  if (p?.tasks.some((t) => late(t) && t.owner === user))
    list.push(["tasks", "Bạn có nhiệm vụ quá hạn", "Cập nhật tiến độ"]);
  if (g)
    list.push([
      "topics",
      teamName(g),
      s.apps[g] && !s.apps[g].representative
        ? "Cần xác nhận đại diện mới"
        : s.apps[g]?.feedback || s.apps[g]?.status || "Cần xác nhận đề tài",
    ]);
  else
    list.push([
      "register",
      "Đăng ký tham gia nhóm",
      s.locked ? "Đã chốt nhóm" : "Hạn " + fmt(s.end),
    ]);
  if (p?.rounds.length)
    list.push(["reviews", "Đánh giá chéo", p.rounds.at(-1)!.title]);
  return list;
}
function Shortcuts() {
  const { s, user, go } = useApp();
  return (
    <>
      {links(s, user).map(([key, title, desc]) => {
        const Icon = nav[key][1];
        return (
          <button key={key} className="shortcut" onClick={() => go(key)}>
            <Icon />
            <div>
              {title}
              <small>{desc}</small>
            </div>
          </button>
        );
      })}
    </>
  );
}
function Home() {
  const { s, user, g, leader, go } = useApp();
  const [creating, setCreating] = useState(false);
  const p = s.projects[g],
    projects = Object.values(s.projects),
    all = Object.keys(s.entries);
  const assigned = all.filter((i) => s.entries[i].group).length,
    gv = user === "gv",
    ql = user === "ql";
  const mine = p?.tasks.filter((t) => t.owner === user) ?? [],
    waiting = p?.tasks.filter((t) => stage(t) === 2).length;
  const round = p?.rounds.at(-1);
  const pairs = projects.flatMap((item) => item.rounds.slice(-1));
  const expected = projects.reduce((n, item) => {
    const size = all.filter(
      (i) => s.entries[i].group === item.id.slice(3),
    ).length;
    return n + (item.rounds.length ? size * (size - 1) : 0);
  }, 0);
  const progress = rate(p?.tasks ?? []);
  return (
    <>
      {gv || ql ? (
        <>
          <Title
            title={ql ? "Quản lý học phần IT4082" : "Tổng quan học phần"}
            sub={"Học kỳ 2026.1 · " + studentIds.length + " sinh viên"}
          >
            <button onClick={() => go("grades")}>Báo cáo học phần</button>
            <button
              className="primary"
              onClick={() => go(ql ? "profiles" : "reviews")}
            >
              {ql ? "Hồ sơ sinh viên" : "Đợt đánh giá"}
            </button>
          </Title>
          <Stats
            items={
              ql
                ? [
                    [
                      "Hồ sơ đầy đủ",
                      Object.values(s.profiles).filter(complete).length,
                    ],
                    ["Đã đăng ký nhóm", all.length + "/" + studentIds.length],
                    [
                      "Chưa có nhóm",
                      studentIds.length - (s.locked ? assigned : 0),
                    ],
                    [
                      "Nhóm chính thức",
                      s.locked
                        ? new Set(
                            all.map((i) => s.entries[i].group).filter(Boolean),
                          ).size
                        : 0,
                    ],
                  ]
                : [
                    [
                      "Phiếu đề tài chờ xử lý",
                      Object.values(s.apps).filter(
                        (a) => a.status === "Chờ xử lý",
                      ).length,
                    ],
                    [
                      "Nhiệm vụ quá hạn",
                      projects.flatMap((x) => x.tasks).filter(late).length,
                    ],
                    [
                      "Đánh giá chéo",
                      expected
                        ? Math.round(
                            (100 *
                              pairs.reduce((n, r) => n + r.forms.length, 0)) /
                              expected,
                          ) + "%"
                        : "—",
                    ],
                    [
                      "Yêu cầu phúc khảo",
                      projects
                        .flatMap((x) => x.summary?.appeals ?? [])
                        .filter((a) => !a.conclusion).length,
                    ],
                  ]
            }
          />
        </>
      ) : (
        <>
          <Title
            title={"Xin chào, " + people[user].split(" ").at(-1)}
            sub={[
              "Học kỳ 2026.1",
              g && teamName(g),
              p && "Dự án: " + s.topics[p.topic].title,
            ]
              .filter(Boolean)
              .join(" · ")}
          >
            {p && <button onClick={() => go("tasks")}>Xem nhiệm vụ</button>}
            <button
              className="primary"
              onClick={() =>
                leader && p && !p.summary ? setCreating(true) : go("profile")
              }
            >
              {leader && p && !p.summary ? "+ Tạo nhiệm vụ" : "Cập nhật hồ sơ"}
            </button>
          </Title>
          {creating && <TaskEditor close={() => setCreating(false)} />}
          {p?.summary ? (
            <Notice tone="green">
              <strong>Dự án đã kết thúc</strong>
              <div>
                {p.summary.published
                  ? "Đã công bố điểm tạm thời. Hạn phúc khảo " +
                    fmt(p.summary.published) +
                    "."
                  : "Giảng viên đang kiểm tra bảng điểm."}
              </div>
            </Notice>
          ) : (
            <Notice tone={leader ? "blue" : "yellow"}>
              <strong>
                {leader && p
                  ? waiting + " nhiệm vụ đang chờ bạn duyệt hoàn thành"
                  : !p
                    ? "Đăng ký nhóm và đề tài"
                    : "Hồ sơ năng lực"}
              </strong>
              <div>
                {leader && p
                  ? "Kiểm tra bản cập nhật mới nhất trước khi duyệt."
                  : !p
                    ? s.locked
                      ? "Xem kết quả phân nhóm và trạng thái đề tài."
                      : "Hạn đăng ký " + fmt(s.end)
                    : "Có thể bổ sung minh chứng để hỗ trợ ghép nhóm. Minh chứng là tùy chọn."}
              </div>
            </Notice>
          )}
          <Stats
            items={[
              [
                "Nhiệm vụ của tôi",
                mine.length,
                <Badge tone="yellow">
                  {
                    mine.filter(
                      (t) => t.due <= day(3) && !late(t) && !t.approved,
                    ).length
                  }{" "}
                  sắp đến hạn
                </Badge>,
              ],
              ["Tiến độ nhóm", progress === null ? "—" : progress + "%"],
              [
                "Đánh giá chéo",
                round
                  ? round.forms.filter((f) => f.from === user).length +
                    "/" +
                    (all.filter((i) => groupOf(s, i) === g).length - 1)
                  : "—",
              ],
              [
                "Hồ sơ năng lực",
                complete(s.profiles[user]) ? "Đã cập nhật" : "Cần bổ sung",
              ],
            ]}
          />
        </>
      )}
      <div className="split">
        {ql ? (
          <Panel title="Mốc thời gian học phần">
            <Table
              headers={["Giai đoạn", "Thời gian", "Trạng thái"]}
              rows={[
                [
                  "Đăng ký nhóm và đề tài",
                  fmt(s.start) + " – " + fmt(s.end),
                  s.locked ? "Đã chốt" : "Hạn đăng ký",
                ],
                [
                  "Thực hiện dự án",
                  fmt(s.courseEnd),
                  projects.length ? "Đã mở" : "Chưa mở",
                ],
                [
                  "Công bố kết quả",
                  projects.filter((x) => x.summary?.published).length +
                    " dự án",
                  "Theo dự án",
                ],
              ]}
            />
          </Panel>
        ) : gv ? (
          <Panel
            title="Tiến độ các nhóm"
            extra={
              <button className="link" onClick={() => go("progress")}>
                Chi tiết
              </button>
            }
          >
            <Table
              headers={["Nhóm", "Dự án", "Tiến độ", "Quá hạn"]}
              rows={Object.entries(s.projects).map(([id, x]) => [
                teamName(id),
                s.topics[x.topic].title,
                <Bar value={rate(x.tasks)} />,
                <Badge tone="red">{x.tasks.filter(late).length}</Badge>,
              ])}
            />
          </Panel>
        ) : (
          <Panel
            title="Việc cần làm"
            extra={
              <button
                className="link"
                onClick={() => go(p ? "tasks" : "register")}
              >
                {p ? "Xem tất cả" : "Xem đăng ký"}
              </button>
            }
          >
            <Table
              headers={["Nhiệm vụ", "Hạn", "Trạng thái"]}
              rows={mine.slice(0, 5).map((t) => [
                <button className="text" onClick={() => go("tasks/" + t.id)}>
                  {t.id} · {t.title}
                </button>,
                fmt(t.due),
                <Status task={t} />,
              ])}
            />
          </Panel>
        )}
        <Panel
          title={
            ql
              ? "Lối tắt"
              : gv
                ? "Cần xử lý"
                : leader
                  ? "Việc của Nhóm trưởng"
                  : "Thông báo"
          }
        >
          <Shortcuts />
        </Panel>
      </div>
    </>
  );
}
function App() {
  const [mode, setMode] = useState<Scenario>(() =>
    Object.hasOwn(scenarios, sessionStorage.mode)
      ? sessionStorage.mode
      : "active",
  );
  const [s, set] = useState<State>(),
    [user, setUser] = useState<string>(sessionStorage.user || ""),
    [path, setPath] = useState(location.hash.slice(1) || "home");
  const [popup, pop] = useState(""),
    [drawer, show] = useState(false),
    [toast, tell] = useState(""),
    [error, fail] = useState(false),
    [search, find] = useState("");
  const timer = useRef(0);
  function notify(msg: string, bad = false) {
    const el = document.querySelector("dialog[open] .dialogToast");
    if (el && bad) {
      el.textContent = msg;
      return;
    }
    tell(msg);
    fail(bad);
    clearTimeout(timer.current);
    timer.current = window.setTimeout(() => tell(""), 4500);
  }
  useEffect(() => {
    let alive = true;
    transact(mode)
      .then((x) => {
        if (alive) set(x);
      })
      .catch((e) => notify(e.message, true));
    return () => {
      alive = false;
    };
  }, [mode]);
  useEffect(() => {
    const fn = () => {
      setPath(location.hash.slice(1) || "home");
      pop("");
      show(false);
      window.scrollTo(0, 0);
    };
    addEventListener("hashchange", fn);
    return () => removeEventListener("hashchange", fn);
  }, []);
  function go(to: string) {
    location.hash = to;
    pop("");
    show(false);
  }
  function login(id: string) {
    sessionStorage.user = id;
    setUser(id);
    go("home");
  }
  if (!s)
    return (
      <p className="pad">
        {toast ||
          (error
            ? "Không mở được dữ liệu mẫu. Hãy cho phép lưu dữ liệu trang rồi tải lại."
            : "Đang tải TeamMatch…")}
      </p>
    );
  if (!Object.hasOwn(people, user)) return <Login login={login} s={s} />;
  const leader = isLeader(s, user),
    g = groupOf(s, user);
  const run = async (act: Act, msg = "Đã lưu thay đổi") => {
    try {
      const data = await transact(mode, s.version, act);
      set(data);
      notify(msg);
      return true;
    } catch (e) {
      notify((e as Error).message, true);
      return false;
    }
  };
  const routes =
    user === "gv"
      ? ["home", "topics", "progress", "reviews", "grades", "appeals"]
      : user === "ql"
        ? ["home", "profiles", "grouping", "grades"]
        : [
            "home",
            "profile",
            "register",
            "topics",
            "tasks",
            "reviews",
            "grades",
            ...(leader ? ["approve"] : []),
          ];
  const current = routes.includes(path.split("/")[0])
    ? path.split("/")[0]
    : "home";
  const name = (key: string) =>
    (
      (user === "gv"
        ? {
            topics: "Đề tài & phiếu ĐK",
            reviews: "Đợt đánh giá chéo",
            grades: "Báo cáo tổng kết",
          }
        : user === "ql"
          ? { grades: "Báo cáo học phần" }
          : {}) as Record<string, string>
    )[key] || nav[key][0];
  const items = {
    home: <Home />,
    profile: <ProfilePage />,
    profiles: <ProfilePage />,
    register: <Registration />,
    grouping: <Grouping />,
    topics: <Topics />,
    tasks: <Tasks id={path.split("/")[1]} />,
    approve: <Approvals />,
    progress: <Progress />,
    reviews: <Reviews />,
    grades: <Grades />,
    appeals: <Grades appeals />,
  };
  const close = () => pop("");
  return (
    <AppContext.Provider value={{ s, user, g, leader, run, notify, go }}>
      <div key={user + mode}>
        {drawer && <div className="backdrop" onClick={() => show(false)} />}
        <aside className={drawer ? "open" : ""}>
          <Logo />
          <button
            title="Đổi bối cảnh demo"
            className="course"
            onClick={() => pop("Bối cảnh demo")}
          >
            <div>
              IT4082 · CNPM<small>{scenarios[mode]}</small>
            </div>
            <ChevronDown />
          </button>
          <h3>Menu</h3>
          {routes.map((key) => {
            const Icon = nav[key][1];
            return (
              <div key={key}>
                {key === "approve" && <h3 className="purple">Nhóm trưởng</h3>}
                <button
                  className={"nav " + (current === key ? "selected" : "")}
                  onClick={() => go(key)}
                >
                  <Icon />
                  {name(key)}
                  {key === "approve" && (
                    <Badge tone="violet">
                      {s.projects[g]?.tasks.filter((t) => stage(t) === 2)
                        .length ?? 0}
                    </Badge>
                  )}
                </button>
              </div>
            );
          })}
          <button className="account" onClick={() => pop("Tài khoản demo")}>
            <Person
              id={user}
              sub={
                role(user, s) +
                (studentIds.includes(user) ? " · " + mssv(user) : "")
              }
            />
          </button>
        </aside>
        <main className="workspace">
          <header>
            <button
              className="icon mobile"
              onClick={() => show(true)}
              aria-label="Mở menu"
            >
              <Menu />
            </button>
            <span>TeamMatch / {name(current)}</span>
            <div className="actions">
              <button
                className="icon"
                aria-label="Tìm kiếm"
                onClick={() => {
                  find("");
                  pop("Tìm kiếm");
                }}
              >
                <Search />
              </button>
              <button
                className="icon bell"
                aria-label="Thông báo"
                onClick={() => pop("Thông báo")}
              >
                <Bell />
              </button>
              <button className="user" onClick={() => pop("Tài khoản demo")}>
                <Person id={user} sub="" />
                <ChevronDown />
              </button>
            </div>
          </header>
          <article key={path}>{items[current as keyof typeof items]}</article>
        </main>
        {popup && (
          <Modal title={popup} close={close}>
            {popup === "Thông báo" ? (
              <Shortcuts />
            ) : popup === "Tìm kiếm" ? (
              <>
                <input
                  autoFocus
                  placeholder="Tìm trang hoặc nhiệm vụ…"
                  value={search}
                  onChange={(e) => find(e.target.value)}
                />
                {[
                  ...routes.map((k) => [k, name(k)]),
                  ...(s.projects[g]?.tasks ?? []).map((t) => [
                    "tasks/" + t.id,
                    t.id + " · " + t.title,
                  ]),
                ]
                  .filter((x) =>
                    x[1].toLowerCase().includes(search.toLowerCase()),
                  )
                  .map(([k, v]) => (
                    <button className="shortcut" key={k} onClick={() => go(k)}>
                      {v}
                    </button>
                  ))}
              </>
            ) : popup === "Tài khoản demo" ? (
              <>
                <button
                  className="primary"
                  onClick={() => pop("Bối cảnh demo")}
                >
                  {scenarios[mode]} · Đổi bối cảnh
                </button>
                {Object.keys(people).map((id) => (
                  <button
                    className="shortcut"
                    key={id}
                    onClick={() => login(id)}
                  >
                    <Person id={id} sub={role(id, s) + " · " + email(id)} />
                  </button>
                ))}
                <button onClick={() => login("")}>Đăng xuất</button>
                <a href="./">Quay lại bản kết nối máy chủ</a>
              </>
            ) : (
              <>
                <p>
                  Dữ liệu mẫu lưu riêng trên trình duyệt cho từng bối cảnh. Chọn
                  tên tài khoản để đổi vai trò.
                </p>
                {Object.entries(scenarios).map(([id, title]) => (
                  <button
                    key={id}
                    className={mode === id ? "primary" : ""}
                    onClick={() => {
                      if (mode !== id) {
                        sessionStorage.mode = id;
                        set(undefined);
                        setMode(id as Scenario);
                      }
                      go("home");
                    }}
                  >
                    {title}
                  </button>
                ))}
                <button
                  className="danger"
                  onClick={() => {
                    if (
                      confirm(
                        "Khôi phục dữ liệu mẫu của bối cảnh này? Các thay đổi và tệp đã thêm trong bối cảnh sẽ mất.",
                      )
                    )
                      run((x) => {
                        const old = x.version;
                        Object.keys(x).forEach((k) =>
                          Reflect.deleteProperty(x, k),
                        );
                        Object.assign(x, seed(mode), { version: old });
                      }).then((ok) => {
                        if (ok) go("home");
                      });
                  }}
                >
                  Khôi phục bối cảnh hiện tại
                </button>
              </>
            )}
          </Modal>
        )}
        {toast && (
          <div className={"toast " + (error ? "red" : "green")} role="status">
            {error ? <CircleAlert /> : <CheckCircle2 />}
            {toast}
          </div>
        )}
      </div>
    </AppContext.Provider>
  );
}
createRoot(document.getElementById("root")!).render(
  new URLSearchParams(location.search).get("offline") === "1" ? (
    <App />
  ) : (
    <Connected nav={nav} logo={<Logo />} />
  ),
);
