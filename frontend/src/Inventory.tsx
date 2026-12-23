import { useState } from "react";
import {
  Pencil,
  Plus,
  Search,
  Trash2,
  Sparkles,
  ShoppingBasket,
  PackageCheck,
  Check,
  Carrot,
  Refrigerator,
} from "lucide-react";
import {
  day,
  days,
  vn,
  number,
  api,
  type Kitchen,
  type Row,
  type Body,
} from "./api";
import { Harvest } from "./Art";
export const emoji = (name: string) =>
  (
    ({
      "Trứng gà": "🥚",
      "Cà chua": "🍅",
      "Dầu ăn": "🫗",
      Muối: "🧂",
      "Đậu phụ": "🍱",
      "Hành lá": "🌱",
      "Thịt heo": "🥩",
      "Rau muống": "🥬",
      Tỏi: "🧄",
      Gạo: "🍚",
      "Đậu phộng": "🥜",
      "Dưa chuột": "🥒",
      "Sữa tươi": "🥛",
      Chuối: "🍌",
      "Thịt gà": "🍗",
      "Cà rốt": "🥕",
    }) as Record<string, string>
  )[name] || "🧺";
export function Fridge(k: Kitchen) {
  const [q, search] = useState(""),
    [cat, filter] = useState(""),
    [mode, setMode] = useState(0);
  const lots = k.lots.filter((l) => l.remaining > 0);
  const soon = lots.filter((l) => days(l.expiry) >= 0 && days(l.expiry) <= 3),
    late = lots.filter((l) => days(l.expiry) < 0);
  const show = [lots, soon, late][mode].filter((l) => {
    const f = k.food(l.foodId);
    return (
      (!cat || cat === f.category) &&
      [f.name, ...(f.aliases || []), l.location]
        .join(" ")
        .toLowerCase()
        .includes(q.toLowerCase())
    );
  });
  return (
    <>
      <div className="banner">
        <div>
          <span className="eyebrow">
            <LeafIcon />{" "}
            {new Date().toLocaleDateString("vi-VN", {
              weekday: "long",
              day: "numeric",
              month: "long",
            })}
          </span>
          <h1>Hôm nay nấu gì?</h1>
          <p>
            {soon.length
              ? "Có " + soon.length + " lô gần hết hạn. Cùng tận dụng nhé!"
              : "Tìm món ngon từ nguyên liệu trong tủ."}
          </p>
          <button className="primary" onClick={() => k.go("Món ăn")}>
            <Sparkles />
            Gợi ý món ăn
          </button>
        </div>
        <Harvest />
      </div>
      <div className="row heading">
        <h2>Tủ lạnh của tôi</h2>
        <button className="primary" onClick={() => k.open("Thêm thực phẩm")}>
          <Plus />
          Thêm thực phẩm
        </button>
      </div>
      <div className="toolbar">
        <div className="tabs">
          {["Tất cả", "Sắp hết hạn", "Quá hạn"].map((a, i) => (
            <button
              key={a}
              onClick={() => setMode(i)}
              className={i === mode ? "selected" : ""}
            >
              {a} <b>{[lots, soon, late][i].length}</b>
            </button>
          ))}
        </div>
        <div className="tools">
          <div className="field">
            <Search />
            <input
              placeholder="Tìm trong tủ…"
              value={q}
              onChange={(e) => search(e.target.value)}
            />
          </div>
          <select
            aria-label="Nhóm"
            value={cat}
            onChange={(e) => filter(e.target.value)}
          >
            <option value="">Mọi nhóm</option>
            {[...new Set(k.foods.map((f) => f.category))].map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </div>
      </div>
      {!show.length && (
        <div className="blank">
          <Refrigerator />
          <h3>{lots.length ? "Không có lô phù hợp" : "Tủ lạnh đang trống"}</h3>
          <p>
            {lots.length
              ? "Hãy thử thay đổi bộ lọc."
              : "Thêm thực phẩm đang có để theo dõi hạn dùng."}
          </p>
          {!lots.length && (
            <button
              className="secondary"
              onClick={() => k.open("Thêm thực phẩm")}
            >
              Nhập lô đầu tiên
            </button>
          )}
        </div>
      )}
      <div className="gridcards">
        {show.map((l) => {
          const f = k.food(l.foodId),
            d = days(l.expiry);
          return (
            <article key={l.id}>
              <div className="row">
                <span className="pic">{emoji(f.name)}</span>
                <span
                  className={"pill " + (d < 0 ? "red" : d <= 3 ? "amber" : "")}
                >
                  {d < 0
                    ? "Quá hạn"
                    : d === 0
                      ? "Hết hạn hôm nay"
                      : "Còn " + d + " ngày"}
                </span>
              </div>
              <h3>{f.name}</h3>
              <p>
                {number(l.remaining)} {k.unit(f.id)} · {l.location}
              </p>
              <small>
                Hạn {vn(l.expiry)} · Lô #{l.id}
              </small>
              <div className="row foot">
                <button
                  className="link"
                  onClick={() =>
                    k.open(d < 0 ? "Ghi bỏ" : "Ghi sử dụng", { l })
                  }
                >
                  {d < 0 ? "Ghi bỏ" : "Ghi sử dụng"}
                </button>
                <button
                  className="icon"
                  title="Sửa lô"
                  onClick={() => k.open("Sửa lô", { l })}
                >
                  <Pencil />
                </button>
              </div>
            </article>
          );
        })}
      </div>
    </>
  );
}
function LeafIcon() {
  return <Carrot size={16} />;
}
export function Shop(k: Kitchen) {
  const list = k.list,
    items: Row[] = list?.items || [],
    bought = items.filter((x) => x.state === "BOUGHT");
  return (
    <>
      <h2>Đi chợ</h2>
      <div className="row heading">
        <p>
          {bought.length} đã mua ·{" "}
          {items.filter((x) => x.state === "OPEN").length} cần mua
        </p>
        <button className="primary" onClick={() => k.open("Thêm mặt hàng")}>
          <Plus />
          Thêm mặt hàng
        </button>
      </div>
      {!items.length && (
        <div className="blank">
          <ShoppingBasket />
          <h3>Danh sách trống</h3>
          <p>Thêm từng mặt hàng hoặc tạo từ thực đơn.</p>
          <button className="secondary" onClick={() => k.go("Thực đơn")}>
            Lập thực đơn
          </button>
        </div>
      )}
      {Array.from(new Set(items.map((i) => k.food(i.foodId).category))).map(
        (c) => (
          <section className="panel" key={c}>
            <h4>{c}</h4>
            {items
              .filter((i) => k.food(i.foodId).category === c)
              .map((i) => (
                <div key={i.id} className="row item">
                  <span className="pic">{emoji(k.food(i.foodId).name)}</span>
                  <div className="grow">
                    <strong>{k.food(i.foodId).name}</strong>
                    <small>
                      {number(i.actual ?? i.planned)} {k.unit(i.foodId)} ·{" "}
                      {i.origin === "PLAN" ? "Thực đơn" : "Thêm tay"}
                    </small>
                  </div>
                  {i.state === "OPEN" && i.origin === "MANUAL" && (
                    <button
                      className="icon"
                      title="Sửa dòng"
                      onClick={() => k.open("Sửa mặt hàng", { i })}
                    >
                      <Pencil />
                    </button>
                  )}
                  {i.state === "POSTED" ? (
                    <span className="pill">Đã nhập</span>
                  ) : (
                    <button
                      className={i.state === "OPEN" ? "secondary" : "primary"}
                      onClick={() => k.open("Xác nhận mua", { i })}
                    >
                      {i.state === "OPEN" ? (
                        "Đánh dấu"
                      ) : (
                        <>
                          <Check />
                          Đã mua
                        </>
                      )}
                    </button>
                  )}
                </div>
              ))}
          </section>
        ),
      )}
      <div className="row heading">
        {list &&
          items.every((i) => i.origin === "MANUAL" && i.state === "OPEN") && (
            <button className="link" onClick={() => k.open("Sửa danh sách")}>
              Đổi ngày hoặc xóa
            </button>
          )}
        {bought.length > 0 && (
          <button
            className="primary"
            onClick={() => k.open("Nhập hàng đã mua")}
          >
            <PackageCheck />
            Nhập kho ({bought.length})
          </button>
        )}
      </div>
    </>
  );
}
export function Qty({
  value,
  name = "qty",
  max,
}: {
  value: number;
  name?: string;
  max?: number;
}) {
  return (
    <input
      type="number"
      min="0.001"
      step="0.001"
      max={max}
      name={name}
      defaultValue={value}
      required
    />
  );
}
function Place({ l, id = "" }: { l?: Row; id?: string }) {
  return (
    <div className="two">
      <label>
        Hạn dùng
        <input
          type="date"
          required
          name={"expiry" + id}
          defaultValue={l?.expiry}
        />
      </label>
      <label>
        Vị trí
        <input
          required
          name={"location" + id}
          defaultValue={l?.location || "Ngăn mát"}
          maxLength={80}
        />
      </label>
    </div>
  );
}
export function StockForms(k: Kitchen) {
  const { type, l, i, meal } = k.modal,
    list = k.list,
    base = "lists/" + list?.id,
    path = base + "/items/" + i?.id;
  const [food, setFood] = useState(
    i?.foodId || k.foods.find((f) => f.active)?.id,
  );
  const act = (url: string, b?: Body, m = "PUT", v = list?.version) =>
    k.run(() => api(url, b, m, v), "Đã cập nhật");
  const del = (url: string, v?: number) => {
    if (confirm("Xác nhận xóa?")) act(url, undefined, "DELETE", v);
  };
  if (["Thêm thực phẩm", "Thêm mặt hàng", "Sửa mặt hàng"].includes(type)) {
    const fridge = type === "Thêm thực phẩm",
      u = k.food(food).baseUnitId;
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const b = Object.fromEntries(new FormData(e.currentTarget));
          k.run(
            async () => {
              const body = {
                ...b,
                qty: +b.qty,
                foodId: food,
                unitId: +b.unitId,
              };
              if (fridge) return api("lots", body);
              const a = list || (await api("lists", { day: k.date }));
              return api(
                "lists/" + a.id + "/items" + (i ? "/" + i.id : ""),
                body,
                i ? "PUT" : "POST",
                a.version,
              );
            },
            fridge ? "Đã thêm vào tủ" : "Đã lưu mặt hàng",
          );
        }}
      >
        <label>
          Thực phẩm
          <select value={food} onChange={(e) => setFood(+e.target.value)}>
            {k.foods
              .filter((f) => f.active)
              .map((f) => (
                <option key={f.id} value={f.id}>
                  {f.name}
                </option>
              ))}
          </select>
        </label>
        <div className="two">
          <label>
            Số lượng
            <Qty value={i?.planned || 1} />
          </label>
          <label>
            Đơn vị
            <select key={food} name="unitId" defaultValue={u}>
              {k.units
                .filter(
                  (a) =>
                    a.active &&
                    a.dimension === k.units.find((x) => x.id === u)?.dimension,
                )
                .map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.symbol}
                  </option>
                ))}
            </select>
          </label>
        </div>
        {fridge && <Place />}
        <button className="primary">Lưu</button>
        {i && (
          <button type="button" className="danger" onClick={() => del(path)}>
            Xóa dòng
          </button>
        )}
      </form>
    );
  }
  if (type === "Sửa lô")
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const b = Object.fromEntries(new FormData(e.currentTarget));
          act("lots/" + l.id, {
            ...b,
            remaining: +b.remaining,
            version: l.version,
          });
        }}
      >
        <label>
          {k.food(l.foodId).name} ({k.unit(l.foodId)})
          <input
            type="number"
            name="remaining"
            min="0"
            step=".001"
            defaultValue={l.remaining}
            required
          />
        </label>
        <Place l={l} />
        <button className="primary">Lưu thay đổi</button>
        <button
          className="danger"
          type="button"
          onClick={() => del("lots/" + l.id, l.version)}
        >
          <Trash2 />
          Xóa lô nhập nhầm
        </button>
      </form>
    );
  if (type === "Ghi bỏ" || type === "Ghi sử dụng") {
    const rows: Row[] = l
      ? [l]
      : k.lots.filter((x) => days(x.expiry) >= 0 && x.remaining > 0);
    const recipe = k.recipes.find((r) => r.id === meal?.recipeId);
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const b = new FormData(e.currentTarget);
          const lines = rows
            .map((x) => ({
              lotId: x.id,
              version: x.version,
              qty: Number(b.get("qty" + x.id)),
            }))
            .filter((x) => x.qty > 0);
          act(
            "stock-outs",
            {
              kind: type === "Ghi bỏ" ? "WASTE" : "USE",
              lines,
              mealId: meal?.id,
            },
            "POST",
          );
        }}
      >
        {recipe && (
          <p>{recipe.name} · Chỉ nhập lượng thực dùng, bỏ trống lô khác.</p>
        )}
        {rows.map((x) => (
          <label key={x.id}>
            {k.food(x.foodId).name} · {number(x.remaining)} {k.unit(x.foodId)} ·
            Hạn {vn(x.expiry)}
            <input
              type="number"
              min=".001"
              step=".001"
              name={"qty" + x.id}
              max={x.remaining}
              placeholder="Lượng thực tế"
              required={!!l}
              defaultValue={l?.remaining}
            />
          </label>
        ))}
        {rows.length ? (
          <button className="primary">Xác nhận</button>
        ) : (
          <p>Chưa có thực phẩm dùng được.</p>
        )}
      </form>
    );
  }
  if (type === "Sửa danh sách")
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          act(base, { day: new FormData(e.currentTarget).get("date") });
        }}
      >
        <label>
          Ngày mua
          <input name="date" type="date" defaultValue={k.date} required />
        </label>
        <button className="primary">Đổi ngày</button>
        <button type="button" className="danger" onClick={() => del(base)}>
          Xóa danh sách
        </button>
      </form>
    );
  if (type === "Xác nhận mua")
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          act(path + "/mark", {
            bought: true,
            actual: Number(new FormData(e.currentTarget).get("qty")),
          });
        }}
      >
        <label>
          {k.food(i.foodId).name} · Thực mua ({k.unit(i.foodId)})
          <Qty value={i.actual ?? i.planned} />
        </label>
        <button className="primary">Đã mua</button>
        {i.state === "BOUGHT" && (
          <button
            type="button"
            className="secondary"
            onClick={() => act(path + "/mark", { bought: false })}
          >
            Bỏ đánh dấu
          </button>
        )}
      </form>
    );
  if (type === "Nhập hàng đã mua" && list) {
    const rows: Row[] = list.items.filter((x: Row) => x.state === "BOUGHT");
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const b = new FormData(e.currentTarget);
          act(
            base + "/checkout",
            {
              lines: rows.map((x) => ({
                itemId: x.id,
                expiry: b.get("expiry" + x.id),
                location: b.get("location" + x.id),
              })),
            },
            "POST",
          );
        }}
      >
        {rows.map((x) => (
          <section key={x.id}>
            <h3>
              {k.food(x.foodId).name} · {x.actual} {k.unit(x.foodId)}
            </h3>
            <Place id={String(x.id)} />
          </section>
        ))}
        <button className="primary">Kết thúc mua và nhập kho</button>
      </form>
    );
  }
  return null;
}
