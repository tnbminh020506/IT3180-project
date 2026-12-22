/// <reference types="vite/client" />
const base = import.meta.env?.VITE_API_BASE_URL?.replace(/\/$/, "") || "/api";
export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}
export function client(token: string, root = base) {
  async function request(path: string, method = "GET", data?: unknown) {
    const headers = new Headers();
    if (token) headers.set("Authorization", "Bearer " + token);
    if (path.startsWith("/local/session/"))
      headers.set("X-TeamMatch-Local", "1");
    let body: BodyInit | undefined;
    if (data instanceof FormData || typeof data === "string") body = data;
    else if (data !== undefined) {
      headers.set("Content-Type", "application/json");
      body = JSON.stringify(data);
    }
    const res = await fetch(root + path, {
      headers,
      method,
      body,
      cache: "no-store",
      redirect: "error",
    });
    if (!res.ok) {
      const detail = await res.json().catch(() => null);
      const msg: Record<number, string> = {
        401: "Phiên đã hết hạn hoặc mã truy cập không đúng.",
        403: "Bạn không có quyền thực hiện thao tác này.",
        404: "Không tìm thấy dữ liệu.",
        413: "Tệp vượt quá dung lượng cho phép.",
        500: "Máy chủ gặp lỗi. Hãy kiểm tra kết nối API.",
      };
      throw new ApiError(
        res.status,
        msg[res.status] ||
          detail?.error ||
          "Không thực hiện được yêu cầu (" + res.status + ").",
      );
    }
    return res;
  }
  async function api<T = void>(
    path: string,
    method = "GET",
    data?: unknown,
  ): Promise<T> {
    const res = await request(path, method, data);
    const text = await res.text();
    if (!text) return undefined as T;
    if (!res.headers.get("content-type")?.includes("json"))
      throw new Error("Phản hồi không hợp lệ. Hãy kiểm tra địa chỉ API.");
    const out = JSON.parse(text);
    if (out?.status === "FULL" || out?.choice?.status === "FULL")
      throw new ApiError(
        409,
        "Đề tài đã đủ nhóm. Đơn được giữ lại, hãy chọn đề tài khác.",
      );
    return out;
  }
  async function download(path: string, file: string) {
    const url = URL.createObjectURL(await (await request(path)).blob());
    const a = document.createElement("a");
    a.href = url;
    a.download = file;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  return { api, download };
}
export type Api = ReturnType<typeof client>["api"];
export const explain = (e: unknown) =>
  e instanceof TypeError
    ? "Không kết nối được API. Kiểm tra máy chủ và thử lại."
    : e instanceof Error
      ? e.message
      : "Không thể tải dữ liệu.";
export const enc = encodeURIComponent;
