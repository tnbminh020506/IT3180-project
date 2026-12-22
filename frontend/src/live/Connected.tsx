import { useState, useEffect, useMemo, useRef, type ReactNode } from "react";
import {
  ArrowRight,
  LogOut,
  Menu,
  RefreshCw,
  CheckCircle2,
  ChevronDown,
  type LucideIcon,
} from "lucide-react";
import {
  Badge,
  Field,
  Form,
  Modal,
  Notice,
  Panel,
  Stats,
  Table,
  Title,
  Bar,
} from "../ui";
import { client, ApiError, explain } from "./api";
import {
  LiveContext,
  loadWorkspace,
  useLive,
  dateTime,
  type Selection,
  type Workspace,
} from "./workspace";
import { Groups, Profile, Topics } from "./Groups";
import { Tasks, Progress } from "./Tasks";
import { Reviews, Grades } from "./Results";
const tokenKey = "teammatch.api.session";
const roles: Record<string, string> = {
  ql: "Quản lý học phần",
  gv: "Giảng viên",
};
type Brand = { nav: Record<string, [string, LucideIcon]>; logo: ReactNode };
function Login({
  enter,
  error,
  logo,
}: {
  enter: (token: string) => void;
  error: string;
  logo: ReactNode;
}) {
  const [accounts, set] = useState<Record<string, string>>({});
  const [problem, fail] = useState("");
  useEffect(() => {
    if (["localhost", "127.0.0.1"].includes(location.hostname))
      client("")
        .api<Record<string, string>>("/local/accounts")
        .then(set)
        .catch(() => set({}));
  }, []);
  async function quick(id: string) {
    try {
      enter(
        (
          await client("").api<{ token: string }>(
            "/local/session/" + id,
            "POST",
          )
        ).token,
      );
    } catch (e) {
      fail(explain(e));
    }
  }
  const local = !!Object.keys(accounts).length;
  const tokenForm = (
    <Form submit={(v) => enter(v.token.replace(/^Bearer +/i, ""))}>
      <Field label="Mã truy cập do máy chủ cấp" type="password" name="token" />
      <button className="dark">Đăng nhập</button>
    </Form>
  );
  return (
    <main className="login">
      <div className="panel loginCard">
        {logo}
        <h1>Đăng nhập</h1>
        <div className="sub">
          Hệ thống hình thành nhóm và điều phối dự án học phần
        </div>
        {(problem || error) && <Notice tone="red">{problem || error}</Notice>}
        {local ? (
          <>
            <h3>Tài khoản thử nghiệm · Máy chủ cục bộ</h3>
            <div className="stack">
              {["an", "binh", "gv", "ql", "mai", "huy"]
                .filter((id) => accounts[id])
                .map((id) => (
                  <button className="role" key={id} onClick={() => quick(id)}>
                    <span className="avatar">
                      {accounts[id]
                        .split(" ")
                        .slice(-2)
                        .map((x) => x[0])
                        .join("")}
                    </span>
                    <div>
                      {accounts[id]}
                      <small>{roles[id] || "Sinh viên"}</small>
                    </div>
                    <ArrowRight />
                  </button>
                ))}
              <details>
                <summary>Đăng nhập bằng mã truy cập</summary>
                {tokenForm}
              </details>
            </div>
          </>
        ) : (
          tokenForm
        )}
        <p>
          <a href="?offline=1">Mở bản mẫu ngoại tuyến</a>
        </p>
      </div>
    </main>
  );
}
export default function Connected(props: Brand) {
  const [token, set] = useState(sessionStorage.getItem(tokenKey) || "");
  const [error, fail] = useState("");
  function enter(value: string, msg = "") {
    fail(msg);
    set(value);
    if (value) sessionStorage.setItem(tokenKey, value);
    else {
      sessionStorage.removeItem(tokenKey);
      sessionStorage.removeItem("teammatch.selection");
      document.title = "TeamMatch";
    }
  }
  return token ? (
    <Shell {...props} token={token} logout={(msg) => enter("", msg)} />
  ) : (
    <Login enter={enter} error={error} logo={props.logo} />
  );
}
function Shell({
  token,
  logout,
  nav,
  logo,
}: Brand & { token: string; logout: (error?: string) => void }) {
  const { api, download } = useMemo(() => client(token), [token]);
  const [workspace, set] = useState<Workspace>();
  const [selection, choose] = useState<Selection>({});
  const [page, select] = useState("home");
  const [drawer, show] = useState(false);
  const [picker, pick] = useState(false);
  const [busy, lock] = useState(false);
  const [error, fail] = useState("");
  const [saved, notify] = useState(false);
  const [revision, bump] = useState(0);
  const request = useRef(0);
  function go(next: string) {
    select(next);
    show(false);
    fail("");
    window.scrollTo(0, 0);
  }
  function problem(e: unknown) {
    if (e instanceof ApiError && e.status === 401) logout(explain(e));
    else {
      fail(explain(e));
      window.scrollTo(0, 0);
    }
  }
  async function refresh(next = selection) {
    const seq = ++request.current;
    lock(true);
    fail("");
    try {
      const w = await loadWorkspace(api, next);
      if (seq !== request.current) return;
      document.title = "TeamMatch · " + w.course.id;
      set(w);
      const selected = {
        course: w.course.id,
        round: w.round?.id,
        project: w.project?.project_id,
      };
      choose(selected);
      sessionStorage.setItem("teammatch.selection", JSON.stringify(selected));
      bump((v) => v + 1);
    } catch (e) {
      if (seq === request.current) problem(e);
    } finally {
      if (seq === request.current) lock(false);
    }
  }
  useEffect(() => {
    const stored = sessionStorage.getItem("teammatch.selection");
    let initial: Selection = {};
    if (stored)
      try {
        initial = JSON.parse(stored) ?? {};
      } catch {
        sessionStorage.removeItem("teammatch.selection");
      }
    void refresh(initial);
    return () => {
      request.current++;
    };
  }, [api]);
  useEffect(() => {
    if (saved) {
      const t = setTimeout(() => notify(false), 2600);
      return () => clearTimeout(t);
    }
  }, [saved]);
  async function run(path: string, data?: unknown, method = "POST") {
    if (busy) return false;
    lock(true);
    fail("");
    notify(false);
    try {
      await api(path, method, data);
      notify(true);
      await refresh(
        path === workspace?.coursePath + "/rounds"
          ? { course: workspace?.course.id }
          : selection,
      );
      return true;
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) await refresh();
      problem(e);
      return false;
    } finally {
      lock(false);
    }
  }
  if (!workspace)
    return (
      <main className="login">
        <div className="panel loginCard">
          {logo}
          <h1>{error ? "Chưa tải được học phần" : "Đang tải học phần…"}</h1>
          {error && (
            <>
              <Notice tone="red">{error}</Notice>
              <button onClick={() => refresh()}>Thử lại</button>{" "}
              <button onClick={() => logout()}>Đăng xuất</button>
            </>
          )}
        </div>
      </main>
    );
  const w = workspace;
  const routes = [
    "home",
    ...(w.student ? ["profile", "register"] : w.manager ? ["grouping"] : []),
    "topics",
    ...(w.project ? ["tasks", "progress", "reviews", "grades"] : []),
  ];
  const role = w.manager
    ? roles.ql
    : w.teacher
      ? roles.gv
      : w.leader
        ? "Nhóm trưởng"
        : "Sinh viên";
  const current = routes.includes(page) ? page : "home";
  const pages: Record<string, ReactNode> = {
    home: <Overview />,
    profile: <Profile />,
    register: <Groups />,
    grouping: <Groups />,
    topics: <Topics />,
    tasks: <Tasks />,
    progress: <Progress />,
    reviews: <Reviews />,
    grades: <Grades />,
  };
  return (
    <LiveContext.Provider
      value={{
        ...w,
        api,
        revision,
        go,
        run,
        download: (path, file) => download(path, file).catch(problem),
      }}
    >
      {drawer && <div className="backdrop" onClick={() => show(false)} />}
      <aside className={drawer ? "open" : ""}>
        {logo}
        <button className="course" disabled={busy} onClick={() => pick(true)}>
          <div>
            {w.course.id} · {w.course.name}
            <small>
              {w.round
                ? "Đợt " +
                  (w.rounds.length - w.rounds.indexOf(w.round)) +
                  " · " +
                  (w.finalized ? "Đã chốt nhóm" : "Đăng ký")
                : "Chọn học phần"}
            </small>
          </div>
          <ChevronDown />
        </button>
        <h3>Menu</h3>
        {routes.map((k) => {
          const [label, Icon] = nav[k];
          return (
            <button
              key={k}
              className={"nav " + (k === current ? "selected" : "")}
              onClick={() => go(k)}
            >
              <Icon />
              {label}
            </button>
          );
        })}
        <button
          className="account"
          onClick={() => logout()}
          title="Đổi tài khoản"
        >
          <div>
            {w.me.full_name}
            <small>{role}</small>
          </div>
          <LogOut />
        </button>
      </aside>
      <main className="workspace">
        <header>
          <button
            className="icon mobile"
            aria-label="Menu"
            onClick={() => show(true)}
          >
            <Menu />
          </button>
          <span>TeamMatch / {nav[current][0]}</span>
          <div className="actions">
            <button
              className="icon"
              disabled={busy}
              title="Đồng bộ dữ liệu"
              aria-label="Đồng bộ dữ liệu"
              onClick={() => refresh()}
            >
              <RefreshCw />
            </button>
            <button
              className="user"
              title="Đăng xuất và đổi tài khoản"
              onClick={() => logout()}
            >
              {w.me.full_name}
              <LogOut />
            </button>
          </div>
        </header>
        <article>
          {error && (
            <div role="alert">
              <Notice tone="red">
                {error} <button onClick={() => refresh()}>Tải lại</button>
              </Notice>
            </div>
          )}
          {w.projects.length > 1 && (
            <select
              disabled={busy}
              aria-label="Dự án"
              value={w.project.project_id}
              onChange={(e) =>
                refresh({ ...selection, project: e.target.value })
              }
            >
              {w.projects.map((a) => (
                <option key={a.id} value={a.project_id}>
                  {a.name} · {w.topicName(a)}
                </option>
              ))}
            </select>
          )}
          {w.student &&
            w.own?.team_id &&
            !w.entries.some(
              (e) => e.application_id === w.own?.id && e.team_role === "LEADER",
            ) &&
            current !== "register" &&
            w.project && (
              <Notice>
                Nhóm chưa có nhóm trưởng.{" "}
                <button onClick={() => go("register")}>
                  Ghi nhận lựa chọn của nhóm
                </button>
              </Notice>
            )}
          <div
            className="stack"
            inert={busy}
            key={[
              current,
              selection.course,
              selection.round,
              selection.project,
            ].join("/")}
          >
            {pages[current]}
          </div>
        </article>
      </main>
      {picker && (
        <Modal title="Học phần và đợt phân nhóm" close={() => pick(false)}>
          {w.courses.map((c) => (
            <button
              key={c.id}
              className={c.id === w.course.id ? "selected" : ""}
              onClick={() => {
                pick(false);
                go("home");
                refresh({ course: c.id });
              }}
            >
              {c.id} · {c.name}
            </button>
          ))}
          {w.rounds.map((r, i) => (
            <button
              className="shortcut"
              key={r.id}
              onClick={() => {
                pick(false);
                go("home");
                refresh({ course: w.course.id, round: r.id });
              }}
            >
              Đợt {w.rounds.length - i} · {dateTime(r.openedAt)} –{" "}
              {dateTime(r.closedAt)}
            </button>
          ))}
        </Modal>
      )}
      {saved && !error && (
        <div className="toast green" role="status">
          <CheckCircle2 />
          Máy chủ đã lưu thay đổi
        </div>
      )}
    </LiveContext.Provider>
  );
}
function Overview() {
  const w = useLive();
  const { tasks } = w.board;
  const counts = [
    tasks.length,
    tasks.filter((t) => t.approval_status === "APPROVED").length,
    tasks.filter((t) => t.approval_status === "PENDING").length,
    tasks.filter(
      (t) =>
        t.approval_status !== "APPROVED" && Date.parse(t.deadline) < Date.now(),
    ).length,
  ];
  return (
    <>
      <Title
        title={"Xin chào, " + w.me.full_name}
        sub={w.course.id + " · " + w.course.name}
      >
        <Badge tone="green">Đã kết nối máy chủ</Badge>
      </Title>
      {w.project ? (
        <>
          <Stats
            items={[
              "Tổng nhiệm vụ",
              "Đã hoàn thành",
              "Chờ duyệt",
              "Quá hạn",
            ].map((s, i) => [s, counts[i]])}
          />
          <div className="split">
            <Panel
              title={w.topicName(w.project)}
              extra={<Badge tone="purple">{w.project.name}</Badge>}
            >
              <Bar
                value={
                  tasks.length
                    ? Math.round((100 * counts[1]) / tasks.length)
                    : 0
                }
              />
              <Table
                headers={["Nhiệm vụ", "Người phụ trách", "Hạn nộp"]}
                rows={tasks.map((t) => [
                  t.title,
                  w.name(t.member_id),
                  dateTime(t.deadline),
                ])}
              />
              <button className="primary" onClick={() => w.go("tasks")}>
                Bảng nhiệm vụ <ArrowRight />
              </button>
            </Panel>
            <Panel title="Thành viên nhóm">
              {w.members.map((m) => (
                <div key={m.student_id} className="between">
                  <div>
                    {m.full_name}
                    <small>{m.preferred_role}</small>
                  </div>
                  <Badge tone={m.team_role === "LEADER" ? "purple" : "gray"}>
                    {m.team_role === "LEADER" ? "Nhóm trưởng" : "Thành viên"}
                  </Badge>
                </div>
              ))}
              <button onClick={() => w.go(w.active ? "reviews" : "grades")}>
                {w.active ? "Đánh giá chéo" : "Kết quả học phần"}
                <ArrowRight />
              </button>
            </Panel>
          </div>
        </>
      ) : w.teacher ? (
        <Topics />
      ) : (
        <Groups />
      )}
    </>
  );
}
