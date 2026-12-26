export type Row = { id: number; [key: string]: any };
export type Body = Record<string, any>;
export type Action = (
  url: string,
  body?: Body,
  method?: string,
  version?: number,
) => Promise<any>;
export function day(offset = 0) {
  const date = new Date(Date.now() + offset * 86400000);
  return new Intl.DateTimeFormat("sv-SE", {
    timeZone: "Asia/Ho_Chi_Minh",
  }).format(date);
}
export function days(date: string) {
  return Math.round((Date.parse(date) - Date.parse(day())) / 86400000);
}
export const vn = (date: string) => date.split("-").reverse().join("/");
export const number = (v: number) =>
  new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 3 }).format(v);
export const slots: Record<string, string> = {
  AM: "Bữa sáng",
  NOON: "Bữa trưa",
  PM: "Bữa tối",
};
let token = "";
export function session(value: string) {
  token = value;
}
export const api: Action = async (
  url,
  body,
  method = body ? "POST" : "GET",
  version,
) => {
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    "Idempotency-Key": crypto.randomUUID(),
  };
  if (token) headers.Authorization = "Bearer " + token;
  if (version !== undefined) headers["X-Version"] = String(version);
  const send = () =>
    fetch("/api/v1/" + url, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
    });
  let res;
  try {
    res = await send();
  } catch {
    res = await send().catch(() => {
      throw Error("Không kết nối được máy chủ. Hãy kiểm tra lại mạng.");
    });
  }
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) {
    if (res.status === 401 && token) window.dispatchEvent(new Event("expired"));
    throw Error(
      data?.message ||
        (
          {
            401: "Phiên đã hết hạn. Vui lòng đăng nhập lại.",
            403: "Bạn không có quyền thực hiện.",
            400: "Kiểm tra lại dữ liệu nhập.",
          } as Record<number, string>
        )[res.status] ||
        "Chưa thể hoàn tất. Hãy tải lại dữ liệu.",
    );
  }
  return data;
};
export type Data = {
  lots: Row[];
  foods: Row[];
  units: Row[];
  recipes: Row[];
  alerts: Row[];
  list?: Row;
  plan: Body;
};
export type Kitchen = Data & {
  food: (id: number) => Row;
  unit: (id: number) => string;
  date: string;
  run: (
    task: () => Promise<any>,
    message?: string,
    next?: string,
  ) => Promise<void>;
  close: () => void;
  open: (type: string, data?: Body) => void;
  go: (page: string) => void;
  modal: Body;
};
export const empty: Data = {
  lots: [],
  foods: [],
  units: [],
  recipes: [],
  alerts: [],
  plan: { meals: [], version: 0 },
};
