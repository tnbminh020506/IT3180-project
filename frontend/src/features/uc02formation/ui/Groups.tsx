import { useState } from "react";
import {
  check,
  complete,
  day,
  fmt,
  roles,
  studentIds,
  teamName,
  members,
  groups,
  open,
  people,
  used,
  register,
  suggest,
  finalize,
  submitChoice,
  decideTopic,
  takeover,
  recordLeader,
  type State,
} from "../../../shared/domain.ts";
import {
  Field,
  Form,
  Title,
  Panel,
  Table,
  Person,
  Notice,
  Empty,
  Badge,
  Bar,
  Tabs,
  Modal,
  Submit,
  Stats,
  useApp,
} from "../../../shared/ui";
function catalog(s: State) {
  return Object.fromEntries(
    Object.entries(s.topics).map(([id, t]) => [
      id,
      t.title + " · " + used(s, id) + "/" + t.capacity,
    ]),
  );
}
const options = (arr: string[]) => Object.fromEntries(arr.map((x) => [x, x]));
export function Registration() {
  const { s, user, g, go, run, notify } = useApp(),
    entry = s.entries[user],
    app = s.apps[g];
  const [team, setTeam] = useState(!!g),
    [target, setTarget] = useState(g || "new"),
    [message, msg] = useState("");
  const locked = s.locked || !open(s) || app?.status === "Đã chốt";
  const ids = members(s, g);
  const [topic, pick] = useState(entry?.preference || "");
  const choice = team && !s.apps[target];
  return (
    <>
      <Title
        title="Đăng ký tham gia nhóm"
        sub={
          "Hạn đăng ký " +
          fmt(s.end) +
          " · Nhóm chưa đủ người vẫn có thể gửi đơn."
        }
      >
        <Badge>
          {s.locked ? "Đã chốt nhóm" : entry ? "Đã đăng ký" : "Chưa đăng ký"}
        </Badge>
        {!locked && (
          <button form="registration" className="primary">
            {entry ? "Cập nhật đăng ký" : "Gửi đăng ký"}
          </button>
        )}
      </Title>
      {message && <Notice tone="yellow">{message}</Notice>}
      <div className="split">
        <div className="stack">
          {locked ? (
            <Panel
              title={g ? teamName(g) : entry ? "Danh sách chờ" : "Chưa đăng ký"}
            >
              {g && (
                <>
                  <Table
                    headers={["Thành viên", "Vị trí", "Vai trò"]}
                    rows={ids.map((i) => [
                      <Person id={i} />,
                      s.entries[i].role,
                      s.leaders[g] === i ? "Nhóm trưởng" : "Thành viên",
                    ])}
                  />
                  {s.locked && !s.leaders[g] && (
                    <Form
                      submit={(v) => {
                        if (
                          confirm(
                            "Ghi nhận " +
                              people[v.leader] +
                              " là nhóm trưởng theo lựa chọn chung?",
                          )
                        )
                          run((x) => recordLeader(x, g, user, v.leader));
                      }}
                    >
                      <Field
                        label="Nhóm trưởng do các thành viên thống nhất"
                        name="leader"
                        options={{
                          "": "Chọn thành viên",
                          ...Object.fromEntries(ids.map((i) => [i, people[i]])),
                        }}
                      />
                      <button className="primary">Ghi nhận nhóm trưởng</button>
                    </Form>
                  )}
                  <button onClick={() => go("topics")}>
                    Xem đề tài và dự án
                  </button>
                </>
              )}
              {!g && (
                <Notice>
                  Chưa được xếp nhóm. Hãy liên hệ quản lý học phần.
                </Notice>
              )}
            </Panel>
          ) : (
            <Panel title="Nguyện vọng của bạn">
              <Form
                id="registration"
                submit={async (v) => {
                  let warning = "";
                  const id =
                    target === "new"
                      ? String(
                          Math.max(0, ...groups(s).map(Number)) + 1,
                        ).padStart(2, "0")
                      : target;
                  const ok = await run((x) => {
                    warning = register(
                      x,
                      user,
                      {
                        group: team ? id : "",
                        role: v.role,
                        preference: topic === "proposal" ? "" : topic,
                        note: v.note,
                      },
                      choice
                        ? {
                            topic: topic === "proposal" ? "" : topic,
                            proposal: v.proposal || "",
                            detail: v.detail || "",
                          }
                        : undefined,
                    );
                  }, "Đã lưu đăng ký");
                  if (ok) {
                    setTarget(team ? id : "new");
                    msg(warning);
                    if (warning) notify(warning, true);
                  }
                }}
              >
                Hình thức
                <div className="grid">
                  {["Chưa có nhóm", "Đã có nhóm"].map((t, i) => (
                    <button
                      key={t}
                      type="button"
                      className={"choice " + (team === !!i ? "selected" : "")}
                      onClick={() => {
                        setTeam(!!i);
                        pick("");
                        msg("");
                      }}
                    >
                      {t}
                      <small>
                        {i
                          ? "Có thể bổ sung thành viên sau"
                          : "Đăng ký cá nhân để ghép nhóm"}
                      </small>
                    </button>
                  ))}
                </div>
                {team && (
                  <label>
                    Đơn nhóm
                    <select
                      value={target}
                      onChange={(e) => {
                        setTarget(e.target.value);
                        pick("");
                      }}
                    >
                      <option value="new">Tạo đơn nhóm mới</option>
                      {groups(s).map((k) => (
                        <option value={k} key={k}>
                          {teamName(k)} · {members(s, k).length}/
                          {s.criteria.max}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                <Field
                  name="role"
                  label="Vai trò chuyên môn mong muốn"
                  options={options(roles)}
                  value={entry?.role}
                />
                {!team || choice ? (
                  <>
                    <label>
                      {team ? "Lựa chọn chung của nhóm" : "Đề tài mong muốn"}
                      <select
                        value={topic}
                        required
                        onChange={(e) => pick(e.target.value)}
                      >
                        <option value="">Chọn đề tài</option>
                        {Object.entries(catalog(s)).map(([k, v]) => (
                          <option key={k} value={k}>
                            {v}
                          </option>
                        ))}
                        {team && <option value="proposal">Đề xuất mới</option>}
                      </select>
                    </label>
                    {topic === "proposal" && (
                      <>
                        <Field name="proposal" label="Tên đề xuất" />
                        <Field
                          type="area"
                          name="detail"
                          label="Mô tả đề xuất"
                        />
                      </>
                    )}
                  </>
                ) : (
                  <Notice>
                    {s.topics[s.apps[target].choice.topic]?.title ||
                      s.apps[target].choice.proposal}{" "}
                    · Đại diện{" "}
                    {people[s.apps[target].representative] || "Chưa xác nhận"}
                  </Notice>
                )}
                <Field
                  name="note"
                  type="area"
                  label="Ghi chú cho người phân nhóm"
                  required={false}
                  value={entry?.note}
                />
              </Form>
            </Panel>
          )}
        </div>
        <div className="stack">
          <Panel title="Kiểm tra điều kiện">
            <button className="link" onClick={() => go("profile")}>
              {complete(s.profiles[user])
                ? "Đã cập nhật hồ sơ"
                : "Bổ sung hồ sơ"}
            </button>
            <div>
              {open(s) && !s.locked
                ? "Trong thời hạn đăng ký"
                : "Đã đóng đăng ký nhóm"}
            </div>
            <small>
              Minh chứng không bắt buộc. Mỗi sinh viên có một đăng ký trong đợt.
            </small>
          </Panel>
          {g && (
            <Panel title="Đề tài của nhóm">
              {app && !app.representative
                ? "Cần xác nhận đại diện mới"
                : app?.status || "Chưa xác nhận lựa chọn chung"}
              <button onClick={() => go("topics")}>Đề tài & dự án</button>
            </Panel>
          )}
        </div>
      </div>
    </>
  );
}

export function Topics() {
  const { user, s, g, run, go } = useApp(),
    gv = user === "gv",
    app = s.apps[g];
  const [dialog, show] = useState(""),
    [choice, pick] = useState(""),
    [tab, select] = useState(0),
    [query, search] = useState("");
  const close = () => show(""),
    selected = s.apps[dialog],
    canSubmit =
      g &&
      open(s) &&
      (!app || (app.representative === user && app.status !== "Đã chốt"));
  const filters = ["Tất cả", "Web", "Mobile", "AI / Dữ liệu", "Còn chỗ"];
  const entries = Object.entries(s.topics);
  const list = (
    <Table
      headers={["Đề tài", "Lĩnh vực", "Sức chứa", ""]}
      rows={entries
        .filter(([, t]) => t.title.toLowerCase().includes(query.toLowerCase()))
        .filter(
          ([id, t]) =>
            gv ||
            !tab ||
            filters[tab] === t.field ||
            (tab === 4 && used(s, id) < t.capacity),
        )
        .map(([id, t]) => [
          <>
            {t.title}
            <small>{t.requirements}</small>
          </>,
          t.field,
          used(s, id) + "/" + t.capacity,
          gv ? null : app?.choice.topic === id && app.status !== "Cần sửa" ? (
            <Badge tone="violet">Đã chọn</Badge>
          ) : used(s, id) >= t.capacity ? (
            <Badge tone="red">Đã đủ nhóm</Badge>
          ) : canSubmit ? (
            <button
              className={choice === id ? "primary" : ""}
              onClick={() => pick(id)}
            >
              Chọn
            </button>
          ) : null,
        ])}
    />
  );
  if (!gv && !g)
    return (
      <Empty>
        Hãy tham gia đơn nhóm trước khi xác nhận đề tài.
        <button onClick={() => go("register")}>Đăng ký nhóm</button>
      </Empty>
    );
  return (
    <>
      <Title
        title={gv ? "Đề tài & phiếu đăng ký" : "Kho đề tài"}
        sub={
          fmt(s.start) +
          " – " +
          fmt(s.end) +
          " · Mỗi đơn nhóm chọn một đề tài hoặc một đề xuất"
        }
      >
        {gv ? (
          <>
            <button onClick={() => show("period")}>Thiết lập đợt</button>
            <button className="primary" onClick={() => show("add")}>
              + Thêm đề tài
            </button>
          </>
        ) : (
          canSubmit && (
            <>
              <button onClick={() => show("proposal")}>
                {app?.choice.proposal ? "Sửa đề xuất" : "Đề xuất đề tài mới"}
              </button>
              <button
                className="primary"
                disabled={!choice}
                onClick={async () => {
                  if (
                    await run((x) =>
                      submitChoice(x, g, user, {
                        topic: choice,
                        proposal: "",
                        detail: "",
                      }),
                    )
                  )
                    pick("");
                }}
              >
                Xác nhận đề tài
              </button>
            </>
          )
        )}
      </Title>
      <div className="split">
        <Panel>
          {gv ? (
            <>
              <Tabs
                labels={["Phiếu đăng ký", "Kho đề tài", "Đề xuất mới"]}
                current={tab}
                onChange={select}
              />
              {tab === 1 ? (
                list
              ) : (
                <Table
                  headers={["Nhóm", "Nội dung", "Trạng thái", ""]}
                  rows={Object.entries(s.apps)
                    .filter(([, a]) => !tab || a.choice.proposal)
                    .map(([k, a]) => [
                      teamName(k),
                      <>
                        {s.topics[a.choice.topic]?.title || a.choice.proposal}
                        <small>
                          {people[a.representative] || "Thiếu đại diện"}
                        </small>
                      </>,
                      <Badge tone="violet">{a.status}</Badge>,
                      <button
                        disabled={!a.representative}
                        onClick={() => show(k)}
                      >
                        Xem
                      </button>,
                    ])}
                />
              )}
            </>
          ) : (
            <>
              <div className="between">
                <Tabs current={tab} labels={filters} onChange={select} />
                <input
                  className="search"
                  placeholder="Tìm đề tài…"
                  value={query}
                  onChange={(e) => search(e.target.value)}
                />
              </div>
              {list}
            </>
          )}
        </Panel>
        {gv ? (
          <Panel title="Sức chứa đề tài">
            {entries.map(([id, t]) => (
              <div key={id}>
                {t.title}
                <Bar value={Math.round((used(s, id) * 100) / t.capacity)} />
              </div>
            ))}
          </Panel>
        ) : (
          <Panel title={teamName(g)}>
            {choice && <Notice>Đang chọn {s.topics[choice].title}</Notice>}
            {app ? (
              <>
                <Badge tone="violet">{app.status}</Badge>
                <strong>
                  {s.topics[app.choice.topic]?.title || app.choice.proposal}
                </strong>
                {app.choice.detail}
                {app.representative ? (
                  <Person id={app.representative} sub="Đại diện đăng ký" />
                ) : (
                  <>
                    <Notice tone="yellow">
                      Đại diện cũ đã chuyển nhóm. Nội dung đơn được giữ nguyên.
                    </Notice>
                    <button
                      className="primary"
                      onClick={() => run((x) => takeover(x, g, user))}
                    >
                      Xác nhận làm đại diện mới
                    </button>
                  </>
                )}
                {app.feedback && <Notice tone="yellow">{app.feedback}</Notice>}
              </>
            ) : (
              <Notice>
                Thành viên gửi hợp lệ đầu tiên sẽ đại diện cho đơn nhóm.
              </Notice>
            )}
            {!open(s) && <small>Đã hết thời hạn đăng ký.</small>}
            {s.projects[g] ? (
              <button onClick={() => go("tasks")}>
                {s.projects[g].id} · Xem dự án
              </button>
            ) : (
              <small>Chốt nhóm và đề tài để tạo dự án.</small>
            )}
          </Panel>
        )}
      </div>
      {dialog && (
        <Modal
          title={
            selected
              ? teamName(dialog)
              : dialog === "period"
                ? "Đợt đăng ký nhóm và đề tài"
                : dialog === "add"
                  ? "Thêm đề tài"
                  : "Đề xuất đề tài"
          }
          close={close}
        >
          <Form
            submit={async (v) => {
              const ok = await run((x) => {
                if (dialog === "period") {
                  check(
                    v.start <= v.end && v.end <= x.courseEnd,
                    "Khoảng đăng ký không hợp lệ.",
                  );
                  x.start = v.start;
                  x.end = v.end;
                  return;
                }
                if (!gv) {
                  submitChoice(x, g, user, {
                    topic: "",
                    proposal: v.title,
                    detail: v.detail,
                  });
                  return;
                }
                let id = v.topic;
                if (dialog === "add" || id === "new") {
                  id = "DT" + (Object.keys(x.topics).length + 1);
                  const title = v.title || selected?.choice.proposal;
                  check(title, "Thiếu tên đề tài.");
                  x.topics[id] = {
                    title,
                    requirements: v.detail || selected?.choice.detail || "",
                    field: v.field || "Đề xuất",
                    capacity: +v.capacity || 1,
                  };
                }
                if (selected)
                  decideTopic(x, dialog, id, v.feedback, v.detail || undefined);
              });
              if (ok) {
                pick("");
                close();
              }
            }}
          >
            {selected ? (
              <>
                {selected.representative ? (
                  <Person id={selected.representative} />
                ) : (
                  <Notice tone="yellow">
                    Chờ thành viên xác nhận đại diện mới.
                  </Notice>
                )}
                <strong>
                  {s.topics[selected.choice.topic]?.title ||
                    selected.choice.proposal}
                </strong>
                {selected.choice.detail}
                <Field
                  label="Quyết định"
                  name="topic"
                  required={false}
                  value={selected.choice.topic || "new"}
                  options={{
                    ...(selected.status !== "Đã chốt"
                      ? { "": "Trả lại để sửa" }
                      : {}),
                    ...(selected.choice.proposal && !selected.choice.topic
                      ? { new: "Duyệt đề xuất mới" }
                      : {}),
                    ...catalog(s),
                  }}
                />
                {!selected.choice.topic && (
                  <Field
                    label="Sức chứa nếu duyệt đề xuất"
                    name="capacity"
                    type="number"
                    minimum={1}
                    value={1}
                  />
                )}
                <Field
                  label="Cập nhật yêu cầu của đề tài đã chọn (tùy chọn)"
                  type="area"
                  required={false}
                  name="detail"
                />
                <Field
                  label="Góp ý (bắt buộc khi trả đơn)"
                  type="area"
                  required={false}
                  name="feedback"
                />
              </>
            ) : dialog === "period" ? (
              <>
                <Field
                  label="Bắt đầu"
                  type="date"
                  name="start"
                  value={s.start}
                />
                <Field
                  label="Kết thúc"
                  type="date"
                  name="end"
                  minimum={day()}
                  value={s.end < day() ? day() : s.end}
                />
              </>
            ) : (
              <>
                <Field
                  label="Tên đề tài"
                  name="title"
                  value={app?.choice.proposal}
                />
                <Field
                  label="Mô tả và yêu cầu"
                  name="detail"
                  type="area"
                  value={app?.choice.detail}
                />
                {gv && (
                  <>
                    <Field
                      label="Lĩnh vực"
                      name="field"
                      options={options(filters.slice(1, 4))}
                    />
                    <Field
                      label="Số nhóm tối đa"
                      name="capacity"
                      type="number"
                      minimum={1}
                      value={1}
                    />
                  </>
                )}
              </>
            )}
            <Submit close={close}>
              {selected ? "Xác nhận quyết định" : gv ? "Lưu" : "Gửi đề xuất"}
            </Submit>
          </Form>
        </Modal>
      )}
    </>
  );
}
export function Grouping() {
  const { s, run } = useApp(),
    [edit, setEdit] = useState(false),
    [tab, select] = useState(0);
  const ids = Object.keys(s.entries),
    criteria = s.criteria,
    plan = s.plan;
  const targets = [
    ...new Set([...groups(s), ...Object.values(plan ?? {}).filter(Boolean)]),
  ];
  const next = String(Math.max(...targets.map(Number), 0) + 1).padStart(2, "0");
  const close = () => setEdit(false);
  return (
    <>
      <Title
        title="Phân nhóm"
        sub={
          fmt(s.start) +
          " – " +
          fmt(s.end) +
          " · Quy mô nhóm " +
          criteria.min +
          "–" +
          criteria.max +
          " sinh viên"
        }
      >
        {!s.locked ? (
          <>
            <button onClick={() => setEdit(true)}>Thiết lập tiêu chí</button>
            {!plan && (
              <button
                onClick={() =>
                  run((x) => {
                    x.plan = Object.fromEntries(
                      Object.entries(x.entries).map(([student, e]) => [
                        student,
                        e.group,
                      ]),
                    );
                  }, "Đã lập phương án để xếp thủ công")
                }
              >
                Xếp thủ công
              </button>
            )}
            <button
              className="primary"
              onClick={() =>
                run((x) => {
                  x.plan = suggest(x);
                }, "Đã tạo phương án")
              }
            >
              Tạo gợi ý phân nhóm
            </button>
            {plan && (
              <button
                onClick={() => {
                  if (confirm("Chốt phương án gồm cả danh sách chờ?"))
                    run(finalize);
                }}
              >
                Chốt nhóm
              </button>
            )}
          </>
        ) : (
          <Badge tone="green">Đã chốt nhóm</Badge>
        )}
      </Title>
      <Stats
        items={[
          ["Đã đăng ký", ids.length + "/" + studentIds.length],
          [
            "Hồ sơ còn thiếu",
            studentIds.filter((i) => !complete(s.profiles[i])).length,
          ],
          ["Nhóm", targets.length],
          ["Chưa đăng ký", studentIds.length - ids.length],
        ]}
      />
      <div className="split wide">
        <Panel>
          <Tabs
            labels={["Tất cả", "Chưa có nhóm", "Đã có nhóm"]}
            current={tab}
            onChange={select}
          />
          <Table
            headers={[
              "Sinh viên",
              "Vai trò / CPA",
              "Đề tài & ghi chú",
              "Phân nhóm",
            ]}
            rows={ids
              .filter(
                (i) =>
                  !tab || !!(plan?.[i] ?? s.entries[i].group) === (tab === 2),
              )
              .map((i) => {
                const e = s.entries[i],
                  a = s.apps[e.group],
                  id = plan?.[i] ?? e.group;
                return [
                  <Person id={i} />,
                  <>
                    {e.role} · {s.profiles[i]?.cpa ?? "—"}
                    <small>
                      {s.profiles[i]?.evidence.some((e) => e.verified)
                        ? "Có minh chứng đã xác minh"
                        : "Chưa có minh chứng đã xác minh"}
                    </small>
                  </>,
                  <>
                    {s.topics[a?.choice.topic || e.preference]?.title ||
                      a?.choice.proposal}
                    <small>{e.note}</small>
                  </>,
                  plan && !s.locked && !e.group ? (
                    <select
                      aria-label={"Xếp nhóm " + people[i]}
                      value={id}
                      onChange={(ev) => {
                        const val = ev.target.value;
                        run((x) => {
                          x.plan![i] = val;
                        });
                      }}
                    >
                      <option value="">Chờ</option>
                      {[...targets, next].map((k) => (
                        <option key={k} value={k}>
                          {teamName(k)} {k === next ? "+" : ""}
                        </option>
                      ))}
                    </select>
                  ) : (
                    teamName(id)
                  ),
                ];
              })}
          />
        </Panel>
        <Panel title="Tiêu chí phân nhóm">
          <small>Vai trò bắt buộc</small>
          {criteria.required.join(", ") || "Không bắt buộc"}
          <small>
            Ưu tiên cùng đề tài, vai trò còn thiếu, CPA và minh chứng đã xác
            minh.
          </small>
          {targets.map((k) => (
            <div key={k}>
              {teamName(k)} ·{" "}
              {plan
                ? Object.values(plan).filter((a) => a === k).length
                : members(s, k).length}
              /{criteria.max}
            </div>
          ))}
          <Notice>
            Giữ nguyên thành viên trong đơn nhóm. Có thể xếp thủ công các đăng
            ký cá nhân trong phương án.
          </Notice>
        </Panel>
      </div>
      {edit && (
        <Modal title="Thiết lập tiêu chí" close={close}>
          <Form
            submit={async (v, d) => {
              if (
                await run((x) => {
                  check(+v.min <= +v.max, "Kiểm tra quy mô nhóm.");
                  x.criteria = {
                    min: +v.min,
                    max: +v.max,
                    required: d.getAll("roles").map(String),
                  };
                  delete x.plan;
                })
              )
                close();
            }}
          >
            <div className="grid">
              <Field
                label="Tối thiểu"
                name="min"
                type="number"
                minimum={1}
                value={criteria.min}
              />
              <Field
                label="Tối đa"
                name="max"
                type="number"
                minimum={1}
                value={criteria.max}
              />
            </div>
            Vai trò bắt buộc
            {roles.map((r) => (
              <label className="inline" key={r}>
                <input
                  name="roles"
                  type="checkbox"
                  value={r}
                  defaultChecked={criteria.required.includes(r)}
                />
                {r}
              </label>
            ))}
            <Submit close={close}>Lưu tiêu chí</Submit>
          </Form>
        </Modal>
      )}
    </>
  );
}
