import { useState } from "react";
import { Upload, Lock } from "lucide-react";
import {
  complete,
  studentIds,
  email,
  mssv,
  people,
  stamp,
  check,
  type Profile,
} from "../../../shared/domain.ts";
import { profile } from "../../../shared/demo.ts";
import {
  Title,
  Panel,
  Person,
  Table,
  Form,
  Field,
  Notice,
  Empty,
  Badge,
  Tabs,
  useApp,
  excel,
} from "../../../shared/ui";
export function ProfilePage() {
  const { user, s, run } = useApp();
  const [edit, setEdit] = useState(false),
    [filter, setFilter] = useState(""),
    [tab, select] = useState(0),
    [selected, pick] = useState("");
  const manager = user === "ql",
    id = manager ? selected : user,
    p = s.profiles[id];
  const list = studentIds.filter(
    (k) =>
      [people[k], mssv(k)]
        .join(" ")
        .toLowerCase()
        .includes(filter.toLowerCase()) &&
      (!tab || complete(s.profiles[k]) === (tab === 1)),
  );
  if (manager && !id)
    return (
      <>
        <Title
          title="Hồ sơ sinh viên"
          sub="Mỗi sinh viên có một hồ sơ dùng chung. Minh chứng được xác minh tự động khi kết nối dịch vụ AI."
        >
          <button
            onClick={() =>
              excel(
                "Ho-so",
                ["MSSV", "Họ tên", "Kỹ năng"],
                list.map((k) => [
                  mssv(k),
                  people[k],
                  s.profiles[k]?.skills.join(", ") ?? "",
                ]),
              )
            }
          >
            Xuất danh sách
          </button>
          <button
            className="primary"
            onClick={() =>
              run((x) => {
                for (const k of studentIds) x.profiles[k] ??= profile(k);
              }, "Đã khởi tạo các hồ sơ còn thiếu")
            }
          >
            Khởi tạo hồ sơ
          </button>
        </Title>
        <Panel>
          <div className="between">
            <Tabs
              labels={["Tất cả", "Đã cập nhật", "Còn thiếu"]}
              current={tab}
              onChange={select}
            />
            <input
              className="search"
              placeholder="Tìm theo tên, MSSV…"
              value={filter}
              onChange={(e) => setFilter(e.target.value)}
            />
          </div>
          <Table
            headers={["Sinh viên", "Kỹ năng", "Minh chứng", "Cập nhật", ""]}
            rows={list.map((k) => {
              const item = s.profiles[k];
              return [
                <Person id={k} />,
                item?.skills.join(", ") || "Chưa khởi tạo",
                item?.evidence.length ?? 0,
                item?.updated ?? "—",
                <button disabled={!item} onClick={() => pick(k)}>
                  Xem
                </button>,
              ];
            })}
          />
        </Panel>
      </>
    );
  if (!p)
    return (
      <Empty>Quản lý học phần cần khởi tạo hồ sơ cho sinh viên này.</Empty>
    );
  if (edit) return <Edit profileData={p} close={() => setEdit(false)} />;
  return (
    <>
      <Title
        title="Hồ sơ năng lực"
        sub={
          people[id] + " · " + mssv(id) + " · Cập nhật lần cuối " + p.updated
        }
      >
        <Badge tone={complete(p) ? "green" : "yellow"}>
          {complete(p) ? "Đã cập nhật" : "Cần bổ sung"}
        </Badge>
        {manager ? (
          <button onClick={() => pick("")}>Danh sách</button>
        ) : (
          <button className="primary" onClick={() => setEdit(true)}>
            Chỉnh sửa hồ sơ
          </button>
        )}
      </Title>
      <Notice tone="yellow">
        Minh chứng là tùy chọn. Thiếu minh chứng chỉ làm giảm trọng số khi ghép
        nhóm.
      </Notice>
      <div className="split">
        <div className="stack">
          <Panel
            title="Thông tin cá nhân"
            extra={<Badge>Do nhà trường cung cấp</Badge>}
          >
            <div className="grid">
              {Object.entries({
                "Họ và tên": people[id],
                MSSV: mssv(id),
                Email: email(id),
                "Liên hệ": p.contact || p.phone || "—",
              }).map(([k, v]) => (
                <div key={k}>
                  <small>{k}</small>
                  {v}
                </div>
              ))}
            </div>
          </Panel>
          <Panel title="Kỹ năng & kinh nghiệm">
            <div className="actions">
              {p.skills.map((skill) => (
                <Badge key={skill} tone="violet">
                  {skill}
                </Badge>
              ))}
            </div>
            {p.experience}
          </Panel>
          <Panel title="Minh chứng năng lực">
            <Table
              headers={["Minh chứng", "Mô tả", "Trạng thái"]}
              rows={p.evidence.map((e) => [
                e.sample ??
                  (e.file ? (
                    <button
                      className="link"
                      onClick={() => {
                        const url = URL.createObjectURL(e.file!);
                        const a = document.createElement("a");
                        a.href = url;
                        a.download = e.file!.name;
                        a.click();
                        setTimeout(() => URL.revokeObjectURL(url), 1000);
                      }}
                    >
                      {e.file.name}
                    </button>
                  ) : (
                    <a href={e.link} target="_blank" rel="noreferrer">
                      {e.link}
                    </a>
                  )),
                e.note,
                <Badge tone="blue">
                  {e.verified ? "Đã xác minh" : "Chờ xác minh AI"}
                </Badge>,
              ])}
            />
          </Panel>
        </div>
        <div className="stack">
          <Panel title="Kết quả học tập" extra={<Lock />}>
            <Table
              headers={["Học kỳ", "GPA", "TC"]}
              rows={[
                ["2025.2", "3.42", 18],
                ["2025.1", "3.15", 20],
                ["2024.2", "3.30", 19],
              ]}
            />
            <div className="between">
              CPA<strong>{p.cpa ?? "Thiếu điểm"} / 4.0</strong>
            </div>
          </Panel>
          <Panel title="Năng lực tổng hợp">
            <strong>IT4082 · CNPM</strong>
            {p.skills.join(" · ")}
            <small>
              Chờ bộ tính năng lực học phần. Demo chỉ dùng CPA và trạng thái
              minh chứng để xếp thứ tự gợi ý.
            </small>
          </Panel>
        </div>
      </div>
    </>
  );
}
function Edit({
  profileData: p,
  close,
}: {
  profileData: Profile;
  close: () => void;
}) {
  const { user, run } = useApp();
  return (
    <Form
      submit={async (v, data) => {
        const ok = await run((s) => {
          const x = s.profiles[user],
            file = data.get("file") as File;
          const skills = [
            ...new Set(
              v.skills
                .split(",")
                .map((k) => k.trim())
                .filter(Boolean),
            ),
          ];
          check(skills.length && v.experience, "Cần kỹ năng và kinh nghiệm.");
          if (file.name || v.link) check(v.note, "Nhập mô tả minh chứng mới.");
          if (file.name) {
            check(
              ["application/pdf", "image/png", "image/jpeg"].includes(
                file.type,
              ) && file.size <= 10485760,
              "Chọn PDF, PNG hoặc JPG tối đa 10 MB.",
            );
            x.evidence.push({ file, note: v.note, link: "", verified: false });
          }
          if (v.link) {
            check(/^https?:./i.test(v.link), "Chỉ dùng liên kết web.");
            x.evidence.push({ link: v.link, note: v.note, verified: false });
          }
          Object.assign(x, {
            skills,
            experience: v.experience,
            contact: v.contact,
            phone: v.phone,
            updated: stamp(),
          });
        });
        if (ok) close();
      }}
    >
      <Title
        title="Chỉnh sửa hồ sơ"
        sub="Kết quả học tập do phòng đào tạo cung cấp."
      >
        <button type="button" onClick={close}>
          Hủy
        </button>
        <button className="primary">Lưu hồ sơ</button>
      </Title>
      <div className="split">
        <Panel title="Thông tin có thể chỉnh sửa">
          <div className="grid">
            <label>
              Họ và tên
              <input disabled value={people[user]} />
            </label>
            <label>
              MSSV
              <input disabled value={mssv(user)} />
            </label>
            <Field
              name="contact"
              type="email"
              label="Email liên hệ"
              value={p.contact}
              required={false}
            />
            <Field
              name="phone"
              label="Số điện thoại"
              value={p.phone}
              required={false}
            />
          </div>
          <Field
            name="skills"
            label="Kỹ năng, cách nhau bằng dấu phẩy"
            value={p.skills.join(", ")}
          />
          <Field
            name="experience"
            label="Kinh nghiệm"
            type="area"
            value={p.experience}
          />
        </Panel>
        <Panel title="Minh chứng năng lực">
          <label className="upload">
            <Upload />
            Chọn tệp PDF, PNG, JPG · tối đa 10 MB
            <input name="file" type="file" accept=".pdf,.jpg,.jpeg,.png" />
          </label>
          <Field label="Link dự án" type="url" name="link" required={false} />
          <Field name="note" label="Mô tả minh chứng mới" required={false} />
          <small>
            Tệp lưu trên thiết bị này. Demo chưa kết nối dịch vụ xác minh AI.
          </small>
        </Panel>
      </div>
    </Form>
  );
}
