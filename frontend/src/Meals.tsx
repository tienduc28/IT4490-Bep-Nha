import { useState } from "react";
import {
  Plus,
  Sparkles,
  X,
  Pencil,
  Check,
  BookOpen,
  CalendarPlus,
} from "lucide-react";
import { api, slots, number, type Kitchen, type Body, type Row } from "./api";
import { emoji } from "./Inventory";

function Needs({ k, needs }: { k: Kitchen; needs: Body[] }) {
  return (
    <div>
      {needs.map((n) => (
        <div className="row item" key={n.foodId}>
          <span>
            {k.food(n.foodId).name}
            <small>
              Cần {number(n.required)} · Có {number(n.available)}{" "}
              {k.unit(n.foodId)}
            </small>
          </span>
          <span className={"pill " + (n.missing ? "amber" : "")}>
            {n.missing
              ? "Thiếu " + number(n.missing) + " " + k.unit(n.foodId)
              : "Đủ"}
          </span>
        </div>
      ))}
    </div>
  );
}
export function Recipes(k: Kitchen) {
  const [q, search] = useState(""),
    [tags, setTags] = useState<string[]>([]),
    [exclude, avoid] = useState<number[]>([]),
    [servings, change] = useState(2),
    [result, set] = useState<Body>();
  const all = k.recipes.filter((r) => r.published);
  const options = Array.from(new Set<string>(all.flatMap((r) => r.tags)));
  const matches: Row[] = result
    ? result.picks
        .map((p: Body) => all.find((r) => r.id === p.recipeId))
        .filter(Boolean)
    : all;
  const shown = matches.filter(
    (r) =>
      [
        r.name,
        ...r.ingredients.flatMap((i: Body) => [
          k.food(i.foodId).name,
          ...(k.food(i.foodId).aliases || []),
        ]),
      ]
        .join(" ")
        .toLowerCase()
        .includes(q.toLowerCase()) &&
      tags.every((t) => r.tags.includes(t)) &&
      r.ingredients.every(
        (i: Body) =>
          !exclude.includes(i.foodId) &&
          (!exclude.length || k.food(i.foodId).verified),
      ),
  );
  return (
    <>
      <h2>Món ăn</h2>
      <section className="panel sage">
        <h3>Gợi ý từ tủ lạnh</h3>
        <p>Ưu tiên nguyên liệu gần hạn và món cần mua thêm ít nhất.</p>
        <div className="two">
          <label>
            Khẩu phần
            <input
              type="number"
              min="1"
              max="100"
              value={servings || ""}
              onChange={(e) => {
                change(+e.target.value);
                set(undefined);
              }}
            />
          </label>
          <label>
            Nguyên liệu cần tránh
            <select
              value=""
              onChange={(e) => {
                avoid([...exclude, +e.target.value]);
                set(undefined);
              }}
            >
              <option disabled value="">
                Chọn thực phẩm
              </option>
              {k.foods
                .filter((f) => !exclude.includes(f.id))
                .map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} {f.aliases.join(" ")}
                  </option>
                ))}
            </select>
          </label>
        </div>
        <div className="actions flex-wrap">
          {options.map((t) => (
            <button
              key={t}
              className={tags.includes(t) ? "primary" : "secondary"}
              onClick={() => {
                setTags(
                  tags.includes(t) ? tags.filter((x) => x !== t) : [...tags, t],
                );
                set(undefined);
              }}
            >
              {t}
            </button>
          ))}
          {exclude.map((x) => (
            <button
              key={x}
              className="danger"
              onClick={() => {
                avoid(exclude.filter((a) => a !== x));
                set(undefined);
              }}
            >
              Tránh {k.food(x).name}
              <X />
            </button>
          ))}
        </div>
        <button
          className="primary"
          disabled={!Number.isInteger(servings) || servings < 1}
          onClick={() =>
            k.run(async () => {
              set(
                await api("suggestions", {
                  day: k.date,
                  servings,
                  excludedFoodIds: exclude,
                  requiredTags: tags,
                }),
              );
            })
          }
        >
          <Sparkles />
          Gợi ý món ăn
        </button>
      </section>
      <div className="row heading">
        <h3>
          {result
            ? result.source === "LOCAL"
              ? "Gợi ý từ công thức nội bộ"
              : "Gợi ý từ Gemini"
            : "Sổ công thức"}
        </h3>
        <input
          className="search"
          placeholder="Tìm món hoặc nguyên liệu…"
          value={q}
          onChange={(e) => search(e.target.value)}
        />
      </div>
      {result && (
        <button className="link mb-4" onClick={() => set(undefined)}>
          Xem tất cả công thức
        </button>
      )}
      {!shown.length && (
        <p>Chưa có món phù hợp. Hãy kiểm tra lại điều kiện đã chọn.</p>
      )}
      <div className="gridcards">
        {shown.map((r) => {
          const pick = result?.picks.find((p: Body) => p.recipeId === r.id);
          return (
            <article key={r.id}>
              <div className="foods">
                {r.ingredients
                  .slice(0, 3)
                  .map((i: Body) => emoji(k.food(i.foodId).name))
                  .join(" ")}
              </div>
              <h3>{r.name}</h3>
              <small>{r.tags.join(" · ")}</small>
              <p>{pick?.reason || r.ingredients.length + " nguyên liệu"}</p>
              <button
                className="link"
                onClick={() => k.open(r.name, { recipe: r, servings, pick })}
              >
                <BookOpen />
                Xem công thức
              </button>
            </article>
          );
        })}
      </div>
    </>
  );
}
const choices = (k: Kitchen) =>
  k.plan.meals
    .filter((m: Row) => !m.cooked)
    .map(({ slot, recipeId, servings }: Row) => ({
      slot,
      recipeId,
      servings,
    })) as Body[];
async function preview(k: Kitchen, rows: Body[]) {
  const data = await api("plans/" + k.date + "/preview", { choices: rows });
  k.open("Xác nhận thực đơn", { data, rows });
}
function Selector({ k, recipe }: { k: Kitchen; recipe?: Row }) {
  return (
    <>
      <label>
        Bữa ăn
        <select name="slot" defaultValue="NOON">
          {Object.entries(slots).map(([v, t]) => (
            <option key={v} value={v}>
              {t}
            </option>
          ))}
        </select>
      </label>
      {!recipe && (
        <label>
          Món
          <select name="recipeId" required>
            {k.recipes
              .filter((r) => r.published)
              .map((r) => (
                <option value={r.id} key={r.id}>
                  {r.name}
                </option>
              ))}
          </select>
        </label>
      )}
      <label>
        Số người
        <input
          name="servings"
          type="number"
          min={1}
          max={100}
          defaultValue={k.modal.servings || 2}
          required
        />
      </label>
    </>
  );
}
function choice(f: HTMLFormElement, id?: number) {
  const b = new FormData(f);
  return {
    recipeId: id || Number(b.get("recipeId")),
    slot: String(b.get("slot")),
    servings: Number(b.get("servings")),
  };
}
export function Planner(k: Kitchen) {
  const [rows, edit] = useState<Body[]>(choices(k));
  const cooked = k.plan.meals.filter((m: Row) => m.cooked);
  const name = (m: Body) =>
    k.recipes.find((r) => r.id === m.recipeId)?.name || "Món đã ẩn";
  return (
    <>
      <h2>Thực đơn</h2>
      <p>Xếp món cho từng bữa rồi kiểm tra lượng cần mua.</p>
      <form
        className="panel inlineform"
        onSubmit={(e) => {
          e.preventDefault();
          const m = choice(e.currentTarget);
          edit([
            ...rows.filter(
              (a) => a.slot !== m.slot || a.recipeId !== m.recipeId,
            ),
            m,
          ]);
        }}
      >
        <Selector k={k} />
        <button className="secondary">
          <Plus />
          Xếp món
        </button>
      </form>
      {Object.entries(slots).map(([slot, title]) => (
        <section className="panel" key={slot}>
          <h3>{title}</h3>
          {cooked
            .filter((m: Row) => m.slot === slot)
            .map((m: Row) => (
              <div key={m.id} className="row item">
                {name(m)}
                <span className="pill">Đã nấu</span>
              </div>
            ))}
          {rows.map((r, i) => {
            if (r.slot !== slot) return null;
            const saved = k.plan.meals.find(
              (m: Row) =>
                m.slot === slot &&
                m.recipeId === r.recipeId &&
                !m.cooked &&
                m.servings === r.servings,
            );
            return (
              <div className="row item flex-wrap" key={i}>
                <strong className="grow">{name(r)}</strong>
                <label className="smallqty">
                  <input
                    aria-label="Số phần"
                    type="number"
                    min="1"
                    value={r.servings || ""}
                    onChange={(e) =>
                      edit(
                        rows.map((x, j) =>
                          i === j ? { ...x, servings: +e.target.value } : x,
                        ),
                      )
                    }
                  />{" "}
                  phần
                </label>
                {saved && (
                  <button
                    className="link"
                    onClick={() => k.open("Ghi sử dụng", { meal: saved })}
                  >
                    Ghi sử dụng
                  </button>
                )}
                <button
                  className="icon"
                  title="Bỏ món"
                  onClick={() => edit(rows.filter((x) => x !== r))}
                >
                  <X />
                </button>
              </div>
            );
          })}
          {!rows.concat(cooked).some((m) => m.slot === slot) && (
            <small>Chưa chọn món</small>
          )}
        </section>
      ))}
      <button className="primary" onClick={() => k.run(() => preview(k, rows))}>
        <Check />
        Xem trước lượng cần mua
      </button>
    </>
  );
}
export function RecipeForms(k: Kitchen) {
  const { data, rows, recipe: r, pick, admin } = k.modal;
  if (admin) return <Editor {...k} />;
  if (r)
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const m = choice(e.currentTarget, r.id);
          k.run(() =>
            preview(k, [
              ...choices(k).filter(
                (a) => a.slot !== m.slot || a.recipeId !== m.recipeId,
              ),
              m,
            ]),
          );
        }}
      >
        <h4>Nguyên liệu gốc · {r.servings} phần</h4>
        {r.ingredients.map((i: Body) => (
          <div className="row" key={i.foodId}>
            {k.food(i.foodId).name}
            <strong>
              {i.qty} {k.unit(i.foodId)}
            </strong>
          </div>
        ))}
        <p>{r.steps}</p>
        {pick && (
          <>
            <h4>Khi nấu riêng · {k.modal.servings} phần</h4>
            <Needs k={k} needs={pick.needs} />
          </>
        )}
        <small>Kiểm tra thành phần và dị ứng trước khi chọn món.</small>
        <div className="two">
          <Selector k={k} recipe={r} />
        </div>
        <button className="primary">
          <CalendarPlus />
          Thêm vào thực đơn
        </button>
      </form>
    );
  if (data)
    return (
      <>
        <p>
          {rows.length} món chưa nấu · {k.date}
        </p>
        <Needs k={k} needs={data.needs} />
        {!rows.length && <p>Toàn bộ món chưa nấu sẽ được bỏ khỏi lịch.</p>}
        <small>
          Số quả lẻ được làm tròn lên theo từng món. Dòng mua thủ công được giữ
          lại.
        </small>
        <button
          className="primary"
          onClick={() =>
            k.run(
              () =>
                api(
                  "plans/" + k.date,
                  { choices: rows, previewId: data.previewId },
                  "PUT",
                  k.plan.version,
                ),
              "Đã lưu thực đơn",
              data.needs.some((n: Body) => n.missing > 0)
                ? "Đi chợ"
                : "Thực đơn",
            )
          }
        >
          Xác nhận và lưu
        </button>
      </>
    );
  return null;
}
const names: Record<string, string> = {
  recipes: "Công thức",
  foods: "Thực phẩm",
  units: "Đơn vị",
};
export function Admin(k: Kitchen) {
  const [type, set] = useState<"recipes" | "foods" | "units">("recipes");
  return (
    <>
      <h2>Quản trị</h2>
      <div className="row heading">
        <div className="tabs">
          {Object.keys(names).map((key) => (
            <button
              key={key}
              className={type === key ? "selected" : ""}
              onClick={() => set(key as typeof type)}
            >
              {names[key]}
            </button>
          ))}
        </div>
        <button
          className="primary"
          onClick={() =>
            k.open("Thêm " + names[type].toLowerCase(), { admin: type })
          }
        >
          <Plus />
          Thêm
        </button>
      </div>
      <section className="panel">
        {k[type].map((x) => (
          <div className="row item" key={x.id}>
            {x.name || x.symbol} {(x.published ?? x.active) ? "" : "(Đã ẩn)"}
            <button
              className="link"
              onClick={() =>
                k.open("Sửa " + names[type].toLowerCase(), { admin: type, x })
              }
            >
              <Pencil />
              Sửa
            </button>
          </div>
        ))}
      </section>
    </>
  );
}
function Editor(k: Kitchen) {
  const { admin: type, x = {} } = k.modal;
  const [parts, set] = useState<Body[]>(
    x.ingredients || [{ foodId: k.foods[0]?.id, qty: 1 }],
  );
  const recipe = type === "recipes",
    food = type === "foods",
    url = "admin/" + type + (x.id ? "/" + x.id : "");
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        const b = Object.fromEntries(new FormData(e.currentTarget)) as Record<
          string,
          string
        >;
        const words = (s: string) =>
          s
            .split(",")
            .map((t) => t.trim())
            .filter(Boolean);
        const body = recipe
          ? {
              name: b.name,
              steps: b.steps,
              servings: +b.servings,
              tags: words(b.tags),
              ingredients: parts,
              published: !!b.active,
            }
          : food
            ? {
                name: b.name,
                category: b.category,
                baseUnitId: +b.unitId,
                aliases: words(b.aliases),
                active: !!b.active,
                verified: !!b.verified,
              }
            : {
                symbol: b.name,
                dimension: b.dimension,
                factor: +b.factor,
                active: !!b.active,
              };
        k.run(() => api(url, body, x.id ? "PUT" : "POST"), "Đã lưu danh mục");
      }}
    >
      <label>
        Tên
        <input name="name" required defaultValue={x.name || x.symbol} />
      </label>
      {recipe ? (
        <>
          <label>
            Khẩu phần
            <input
              type="number"
              min="1"
              name="servings"
              defaultValue={x.servings || 2}
              required
            />
          </label>
          <h4>Định lượng</h4>
          {parts.map((p, i) => (
            <div className="row" key={i}>
              <select
                value={p.foodId}
                onChange={(e) =>
                  set(
                    parts.map((a) =>
                      p === a ? { ...a, foodId: +e.target.value } : a,
                    ),
                  )
                }
              >
                {k.foods
                  .filter((f) => f.active)
                  .map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.name} ({k.unit(f.id)})
                    </option>
                  ))}
              </select>
              <input
                type="number"
                step=".001"
                min=".001"
                required
                value={p.qty || ""}
                onChange={(e) =>
                  set(
                    parts.map((a) =>
                      p === a ? { ...a, qty: +e.target.value } : a,
                    ),
                  )
                }
              />
              <button
                type="button"
                className="icon"
                onClick={() => set(parts.filter((a) => a !== p))}
              >
                <X />
              </button>
            </div>
          ))}
          <button
            type="button"
            className="link"
            onClick={() =>
              set([
                ...parts,
                { foodId: k.foods.find((f) => f.active)?.id, qty: 1 },
              ])
            }
          >
            + Nguyên liệu
          </button>
          <label>
            Nhãn, cách nhau bằng dấu phẩy
            <input name="tags" defaultValue={x.tags?.join(", ")} />
          </label>
          <label>
            Cách nấu
            <textarea name="steps" required defaultValue={x.steps} />
          </label>
        </>
      ) : food ? (
        <>
          <label>
            Nhóm
            <input name="category" required defaultValue={x.category} />
          </label>
          <label>
            Đơn vị gốc
            <select name="unitId" defaultValue={x.baseUnitId}>
              {k.units
                .filter((u) => u.factor === 1 && u.active)
                .map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.symbol}
                  </option>
                ))}
            </select>
          </label>
          <label>
            Tên khác, cách nhau bằng dấu phẩy
            <input name="aliases" defaultValue={x.aliases?.join(", ")} />
          </label>
          <label>
            <input
              type="checkbox"
              name="verified"
              defaultChecked={x.verified}
            />{" "}
            Đã xác minh thành phần
          </label>
        </>
      ) : (
        <>
          <label>
            Nhóm đơn vị
            <select name="dimension" defaultValue={x.dimension}>
              <option>MASS</option>
              <option>VOLUME</option>
              <option>COUNT</option>
            </select>
          </label>
          <label>
            Hệ số
            <input
              name="factor"
              type="number"
              min=".001"
              step=".001"
              defaultValue={x.factor || 1}
              required
            />
          </label>
        </>
      )}
      <label>
        <input
          type="checkbox"
          name="active"
          defaultChecked={x.published ?? x.active ?? true}
        />{" "}
        {recipe ? "Công bố" : "Đang dùng"}
      </label>
      <button className="primary">Lưu</button>
      {x.id && (
        <button
          className="danger"
          type="button"
          onClick={() => {
            if (confirm("Xóa mục này?"))
              k.run(() => api(url, undefined, "DELETE"), "Đã xóa");
          }}
        >
          Xóa
        </button>
      )}
    </form>
  );
}
