import {
  createContext,
  useContext,
  useEffect,
  useRef,
  type ReactNode,
  type FormEvent,
} from "react";
import { CircleAlert, Inbox, X, Info } from "lucide-react";
import { type State, type Act, people, mssv, studentIds } from "./domain.ts";
export type Context = {
  s: State;
  user: string;
  g: string;
  leader: boolean;
  go: (page: string) => void;
  run: (act: Act, message?: string) => Promise<boolean>;
  notify: (msg: string, error?: boolean) => void;
};
export const AppContext = createContext<Context>(null!);
export const useApp = () => useContext(AppContext);
type Content = { children?: ReactNode };
export function Title({
  title,
  sub,
  children,
}: Content & { title: string; sub?: ReactNode }) {
  return (
    <div className="heading">
      <div>
        <h1>{title}</h1>
        {sub && <div className="sub">{sub}</div>}
      </div>
      <div className="actions">{children}</div>
    </div>
  );
}
export function Panel({
  title,
  extra,
  children,
}: Content & { title?: ReactNode; extra?: ReactNode }) {
  return (
    <section className="panel">
      {title && (
        <div className="panelTitle">
          <h2>{title}</h2>
          {extra}
        </div>
      )}
      <div className="pad">{children}</div>
    </section>
  );
}
export function Badge({
  children,
  tone = "gray",
}: Content & { tone?: string }) {
  return <span className={"badge " + tone}>{children}</span>;
}
export function Notice({
  children,
  tone = "blue",
}: Content & { tone?: string }) {
  return (
    <div className={"notice " + tone}>
      {tone === "blue" ? <Info /> : <CircleAlert />}
      <div>{children}</div>
    </div>
  );
}
export function Empty({ children }: Content) {
  return (
    <div className="empty">
      <Inbox />
      {children}
    </div>
  );
}
export function Person({ id, sub }: { id: string; sub?: ReactNode }) {
  return (
    <div className="person">
      <span className="avatar">
        {{ an: "AN", binh: "TB", gv: "LC", ql: "PH" }[id] ||
          people[id]
            .split(" ")
            .map((x) => x[0])
            .filter((_, i, a) => i === 0 || i === a.length - 1)
            .join("")}
      </span>
      <div>
        {people[id]}
        <small>{sub ?? (studentIds.includes(id) ? mssv(id) : "")}</small>
      </div>
    </div>
  );
}
export function Stats({ items }: { items: ReactNode[][] }) {
  return (
    <div className="stats">
      {items.map(([name, value, hint], i) => (
        <section key={i} className="panel stat">
          <small>{name}</small>
          <div className="actions">
            <b>{value}</b>
            {hint}
          </div>
        </section>
      ))}
    </div>
  );
}
export function Bar({ value }: { value: number | null }) {
  return (
    <div className="bar">
      <div>
        <i style={{ width: (value ?? 0) + "%" }} />
      </div>
      {value === null ? "—" : value + "%"}
    </div>
  );
}
export function Table({
  headers,
  rows,
}: {
  headers: string[];
  rows: ReactNode[][];
}) {
  return rows.length ? (
    <div className="scroll">
      <table>
        <thead>
          <tr>
            {headers.map((h, i) => (
              <th key={i}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, i) => (
            <tr key={i}>
              {row.map((v, j) => (
                <td key={j}>{v}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  ) : (
    <Empty>Chưa có dữ liệu</Empty>
  );
}
export function Tabs({
  labels,
  current,
  onChange,
}: {
  labels: string[];
  current: number;
  onChange: (i: number) => void;
}) {
  return (
    <div className="tabs">
      {labels.map((l, i) => (
        <button
          type="button"
          key={l}
          className={current === i ? "selected" : ""}
          onClick={() => onChange(i)}
        >
          {l}
        </button>
      ))}
    </div>
  );
}
export type Values = Record<string, string>;
export function Form({
  submit,
  children,
  id,
}: { submit: (v: Values, form: FormData) => void; id?: string } & Content) {
  function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    submit(
      Object.fromEntries([...data].map(([k, v]) => [k, String(v).trim()])),
      data,
    );
  }
  return (
    <form id={id} onSubmit={onSubmit}>
      {children}
    </form>
  );
}
export function Field({
  label,
  name,
  type = "text",
  value,
  required = true,
  options,
  limit,
  minimum,
  step,
  placeholder,
}: {
  label: string;
  name: string;
  type?: string;
  value?: string | number;
  required?: boolean;
  options?: Record<string, string>;
  limit?: number | string;
  minimum?: number | string;
  step?: number;
  placeholder?: string;
}) {
  const props = { name, defaultValue: value, required, placeholder };
  return (
    <label>
      {label}
      {options ? (
        <select {...props}>
          {Object.entries(options).map(([id, text]) => (
            <option value={id} key={id}>
              {text}
            </option>
          ))}
        </select>
      ) : type === "area" ? (
        <textarea {...props} />
      ) : (
        <input {...props} type={type} max={limit} min={minimum} step={step} />
      )}
    </label>
  );
}
export function Modal({
  title,
  close,
  children,
}: Content & { title: string; close: () => void }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const el = ref.current!;
    el.showModal();
    return () => el.close();
  }, []);
  return (
    <dialog ref={ref} onCancel={close} aria-label={title}>
      <div className="panelTitle">
        <h2>{title}</h2>
        <button className="icon" aria-label="Đóng" onClick={close}>
          <X />
        </button>
      </div>
      <div className="pad">{children}</div>
      <div className="dialogToast" role="alert" />
    </dialog>
  );
}
export function Submit({ close, children }: Content & { close: () => void }) {
  return (
    <footer>
      <button type="button" onClick={close}>
        Hủy
      </button>
      <button className="primary">{children}</button>
    </footer>
  );
}
export async function excel(
  name: string,
  headers: string[],
  rows: (string | number)[][],
) {
  const { default: write } = await import("write-excel-file");
  await write(
    [headers, ...rows].map((r) =>
      r.map((value) =>
        typeof value === "number"
          ? { type: Number, value }
          : { type: String, value },
      ),
    ),
    { fileName: name + ".xlsx", columns: headers.map(() => ({ width: 25 })) },
  );
}
