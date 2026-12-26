import { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import {
  Leaf,
  Refrigerator,
  CalendarDays,
  ShoppingBasket,
  BookOpen,
  LogOut,
  Settings2,
  ArrowRight,
  Mail,
  LockKeyhole,
  Eye,
  EyeOff,
  Bell,
  Check,
  RefreshCw,
  X,
  LoaderCircle,
  ChefHat,
} from "lucide-react";
import * as Dialog from "@radix-ui/react-dialog";
import { Harvest } from "./Art";
import {
  api,
  session,
  day,
  empty,
  type Body,
  type Kitchen,
  type Data,
} from "./api";
import { Fridge, Shop, StockForms } from "./Inventory";
import { Recipes, Planner, RecipeForms, Admin } from "./Meals";
import "./style.css";

function Brand() {
  return (
    <div className="logo">
      <i>
        <Leaf size={24} />
      </i>
      Bếp Nhà
    </div>
  );
}
function Login({
  done,
  expired,
}: {
  done: (r: Body) => void;
  expired: boolean;
}) {
  const [create, setCreate] = useState(false),
    [show, setShow] = useState(false),
    [err, error] = useState(
      expired ? "Phiên đã kết thúc. Hãy đăng nhập lại." : "",
    ),
    [busy, setBusy] = useState(false);
  return (
    <main className="login">
      <section className="poster">
        <Brand />
        <div className="intro">
          <h1>
            Tủ lạnh gọn,
            <br />
            <em>bữa cơm ngon.</em>
          </h1>
          <p>
            Biết trong bếp còn gì, lên thực đơn cho hôm nay và đi chợ vừa đủ.
          </p>
        </div>
        <Harvest />
      </section>
      <div className="login-body">
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setBusy(true);
            error("");
            const credentials = Object.fromEntries(
              new FormData(e.currentTarget),
            );
            try {
              if (create) await api("auth/register", credentials);
              const r = await api("auth/login", credentials);
              session(r.accessToken);
              done({ ...r.profile, email: credentials.email });
            } catch (e) {
              error((e as Error).message);
            } finally {
              setBusy(false);
            }
          }}
        >
          <span className="eyebrow">
            <ChefHat size={18} /> GÓC BẾP CÁ NHÂN
          </span>
          <h2>{create ? "Tạo tài khoản" : "Chào bạn trở lại!"}</h2>
          <p>
            {create
              ? "Bắt đầu sắp xếp căn bếp của riêng bạn."
              : "Đăng nhập để mở căn bếp của bạn."}
          </p>
          <label>
            Email
            <div className="field">
              <Mail />
              <input
                required
                name="email"
                type="email"
                autoComplete="username"
                placeholder="ban@example.com"
              />
            </div>
          </label>
          <label>
            Mật khẩu
            <div className="field">
              <LockKeyhole />
              <input
                required
                name="password"
                type={show ? "text" : "password"}
                minLength={create ? 12 : 1}
                placeholder={create ? "Ít nhất 12 ký tự" : "Nhập mật khẩu"}
                autoComplete={create ? "new-password" : "current-password"}
              />
              <button
                type="button"
                className="icon"
                aria-label="Ẩn hiện mật khẩu"
                onClick={() => setShow(!show)}
              >
                {show ? <EyeOff /> : <Eye />}
              </button>
            </div>
          </label>
          {err && <div role="alert">{err}</div>}
          <button disabled={busy} className="primary w-full">
            {busy ? "Đang mở bếp…" : create ? "Tạo tài khoản" : "Đăng nhập"}
            <ArrowRight />
          </button>
          <div className="center">
            {create ? "Đã có tài khoản?" : "Chưa có tài khoản?"}{" "}
            <button
              type="button"
              className="link"
              onClick={() => {
                setCreate(!create);
                error("");
              }}
            >
              {create ? "Đăng nhập" : "Đăng ký ngay"}
            </button>
          </div>
        </form>
      </div>
    </main>
  );
}

const pages = [
  ["Tủ lạnh", Refrigerator],
  ["Món ăn", BookOpen],
  ["Thực đơn", CalendarDays],
  ["Đi chợ", ShoppingBasket],
  ["Quản trị", Settings2],
] as const;
function App() {
  const [user, setUser] = useState<Body>(),
    [expired, setExpired] = useState(false),
    [page, setPage] = useState("Tủ lạnh");
  const [data, setData] = useState<Data>(empty),
    [date, setDate] = useState(day()),
    [modal, setModal] = useState<Body>({});
  const [busy, waiting] = useState(false),
    [err, error] = useState(""),
    [notice, tell] = useState("");
  const pending = useRef(false),
    gen = useRef(0);
  function reset() {
    session("");
    gen.current++;
    setData(empty);
    setModal({});
    setUser(undefined);
    setPage("Tủ lạnh");
    error("");
    tell("");
    setDate(day());
  }
  useEffect(() => {
    const exit = () => {
      reset();
      setExpired(true);
    };
    window.addEventListener("expired", exit);
    return () => window.removeEventListener("expired", exit);
  }, []);
  async function refresh() {
    const id = ++gen.current;
    const [lots, foods, units, recipes, alerts, lists, plan] =
      await Promise.all(
        [
          "lots",
          "foods",
          "units",
          "recipes",
          "alerts",
          "lists?day=" + date,
          "plans/" + date,
        ].map((path) => api(path)),
      );
    if (gen.current === id)
      setData({ lots, foods, units, recipes, alerts, list: lists[0], plan });
  }
  useEffect(() => {
    if (user) refresh().catch((e) => error(e.message));
  }, [user, date]);
  useEffect(() => {
    if (notice) {
      const t = setTimeout(() => tell(""), 3200);
      return () => clearTimeout(t);
    }
  }, [notice]);
  function close() {
    setModal({});
    error("");
  }
  function go(p: string) {
    close();
    setPage(p);
    window.scrollTo(0, 0);
  }
  const k: Kitchen = {
    ...data,
    date,
    food: (id) =>
      data.foods.find((f) => f.id === id) || { id, name: "Thực phẩm đã ẩn" },
    unit: (id) =>
      data.units.find((u) => u.id === k.food(id).baseUnitId)?.symbol || "",
    modal,
    go,
    open: (type, d = {}) => {
      error("");
      setModal({ type, ...d });
    },
    close,
    run: async (task, msg, next) => {
      if (pending.current) return;
      pending.current = true;
      waiting(true);
      error("");
      try {
        await task();
        if (msg) {
          close();
          if (next) go(next);
          await refresh();
          tell(msg);
        }
      } catch (e) {
        error((e as Error).message);
      } finally {
        pending.current = false;
        waiting(false);
      }
    },
  };
  if (!user) return <Login expired={expired} done={setUser} />;
  const unread = data.alerts.filter((a) => !a.read);
  return (
    <>
      <header>
        <div className="wrap bar">
          <Brand />
          <nav>
            {pages.slice(0, user.role === "ADMIN" ? 5 : 4).map(([n, Icon]) => (
              <button
                key={n}
                className={n === page ? "active" : ""}
                onClick={() => go(n)}
              >
                <Icon />
                {n}
              </button>
            ))}
          </nav>
          <div className="actions">
            <button
              title="Tải lại"
              className="icon"
              onClick={() => k.run(refresh)}
            >
              <RefreshCw />
            </button>
            <button
              title="Nhắc hạn"
              className="icon relative"
              onClick={() => k.open("Nhắc hạn")}
            >
              {!!unread.length && <b className="dot" />}
              <Bell />
            </button>
            <button
              className="avatar"
              title={user.email}
              onClick={() => k.open("Tài khoản")}
            >
              {user.email[0].toUpperCase()}
            </button>
          </div>
        </div>
      </header>
      <main className="wrap home">
        {err && !modal.type && (
          <div role="alert">
            {err}{" "}
            <button className="link" onClick={() => k.run(refresh)}>
              Tải lại
            </button>
          </div>
        )}
        {["Đi chợ", "Thực đơn", "Món ăn"].includes(page) && (
          <div className="date">
            <label>
              Ngày{" "}
              <input
                type="date"
                value={date}
                onChange={(e) => {
                  if (e.target.value) {
                    setDate(e.target.value);
                    setData({ ...data, list: undefined, plan: empty.plan });
                  }
                }}
              />
            </label>
          </div>
        )}
        {page === "Tủ lạnh" ? (
          <Fridge {...k} />
        ) : page === "Đi chợ" ? (
          <Shop key={date} {...k} />
        ) : page === "Thực đơn" ? (
          <Planner key={date + data.plan.version} {...k} />
        ) : page === "Món ăn" ? (
          <Recipes key={date} {...k} />
        ) : (
          <Admin {...k} />
        )}
      </main>
      <Dialog.Root
        open={!!modal.type}
        onOpenChange={(v) => {
          if (!v && !busy) close();
        }}
      >
        <Dialog.Portal>
          <Dialog.Overlay className="veil" />
          <Dialog.Content aria-describedby={undefined} className="modal">
            <div className="row">
              <Dialog.Title>{modal.type}</Dialog.Title>
              <Dialog.Close aria-label="Đóng" className="icon">
                <X />
              </Dialog.Close>
            </div>
            {err && <div role="alert">{err}</div>}
            {modal.type === "Tài khoản" ? (
              <>
                <p>
                  {user.email} ·{" "}
                  {user.role === "ADMIN" ? "Quản trị viên" : "Người dùng"}
                </p>
                <button
                  className="secondary"
                  onClick={() =>
                    k.run(async () => {
                      await api("auth/logout", {});
                      reset();
                      setExpired(false);
                    })
                  }
                >
                  <LogOut />
                  Đăng xuất
                </button>
              </>
            ) : modal.type === "Nhắc hạn" ? (
              <>
                {!data.alerts.length && (
                  <p>Không có thực phẩm nào sắp hết hạn.</p>
                )}
                {data.alerts.map((a) => (
                  <div className="row item" key={a.id}>
                    <span>
                      {
                        k.food(data.lots.find((l) => l.id === a.lotId)?.foodId)
                          .name
                      }{" "}
                      · {a.remaining}{" "}
                      {k.unit(data.lots.find((l) => l.id === a.lotId)?.foodId)}
                      <small>Hạn {a.expiry}</small>
                    </span>
                    {a.read ? (
                      "Đã đọc"
                    ) : (
                      <button
                        className="link"
                        onClick={() =>
                          k.run(
                            () => api("alerts/" + a.id + "/read", {}, "PUT"),
                            "Đã đọc thông báo",
                          )
                        }
                      >
                        Đã xem
                      </button>
                    )}
                  </div>
                ))}
              </>
            ) : (
              <>
                <StockForms {...k} />
                <RecipeForms {...k} />
              </>
            )}
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>
      {busy && (
        <div className="loading">
          <LoaderCircle className="animate-spin" /> Đang xử lý…
        </div>
      )}
      {notice && (
        <div role="status" className="toast">
          <Check />
          {notice}
        </div>
      )}
    </>
  );
}
createRoot(document.getElementById("root")!).render(<App />);
