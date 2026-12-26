package vn.bepnha;

import static org.springframework.http.HttpStatus.*;
import static vn.bepnha.Rule.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class Catalog {
  final Store s;
  final JdbcTemplate db;

  Catalog(Store store) {
    s = store;
    db = s.db;
  }

  record Unit(
      Long id,
      @NotBlank @Size(max = 16) String symbol,
      @Pattern(regexp = "MASS|VOLUME|COUNT") @NotNull String dimension,
      BigDecimal factor,
      boolean active) {}

  record Food(
      Long id,
      @NotBlank @Size(max = 100) String name,
      @NotBlank @Size(max = 60) String category,
      long baseUnitId,
      @NotNull List<@NotBlank @Size(max = 100) String> aliases,
      boolean verified,
      boolean active) {}

  record Portion(long foodId, BigDecimal qty) {}

  record Recipe(
      Long id,
      @NotBlank @Size(max = 120) String name,
      @Positive int servings,
      @NotBlank @Size(max = 5000) String steps,
      @NotNull List<@NotBlank @Size(max = 60) String> tags,
      @NotEmpty List<@NotNull Portion> ingredients,
      boolean published) {}

  @GetMapping("/units")
  List<Unit> units() {
    return db
        .query(
            "select * from unit order by id",
            (r, i) ->
                new Unit(
                    r.getLong("id"),
                    r.getString("symbol"),
                    r.getString("dimension"),
                    r.getBigDecimal("factor"),
                    r.getBoolean("active")))
        .stream()
        .filter(u -> Security.admin() || u.active())
        .toList();
  }

  Unit unit(long id) {
    return units().stream().filter(x -> x.id() == id).findFirst().orElseThrow(Rule::missing);
  }

  List<Food> allFoods() {
    return db.query(
        "select * from food order by id",
        (r, i) ->
            new Food(
                r.getLong("id"),
                r.getString("name"),
                r.getString("category"),
                r.getLong("base_unit_id"),
                db.queryForList(
                    "select alias from food_alias where food_id=?", String.class, r.getLong("id")),
                r.getBoolean("verified"),
                r.getBoolean("active")));
  }

  Food food(long id) {
    return allFoods().stream().filter(f -> f.id() == id).findFirst().orElseThrow(Rule::missing);
  }

  @GetMapping("/foods")
  List<Food> foods(
      @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String category) {
    return allFoods().stream()
        .filter(
            f ->
                (Security.admin() || f.active())
                    && (category.isBlank() || category.equals(f.category()))
                    && (f.name() + " " + String.join(" ", f.aliases()))
                        .toLowerCase()
                        .contains(q.toLowerCase()))
        .toList();
  }

  @GetMapping("/recipes")
  List<Recipe> recipes(
      @RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long foodId) {
    return db
        .query(
            "select * from recipe where owner_id is null or owner_id=? order by id",
            (r, i) ->
                new Recipe(
                    r.getLong("id"),
                    r.getString("name"),
                    r.getInt("servings"),
                    r.getString("steps"),
                    db.queryForList(
                        "select tag from recipe_tag where recipe_id=? order by id",
                        String.class,
                        r.getLong("id")),
                    db.query(
                        "select * from ingredient where recipe_id=? order by id",
                        (p, j) -> new Portion(p.getLong("food_id"), p.getBigDecimal("qty")),
                        r.getLong("id")),
                    r.getBoolean("published")),
            Security.uid())
        .stream()
        .filter(
            x ->
                (Security.admin() || x.published())
                    && x.name().toLowerCase().contains(q.toLowerCase())
                    && (foodId == null
                        || x.ingredients().stream().anyMatch(p -> p.foodId() == foodId)))
        .toList();
  }

  @GetMapping("/recipes/{id}")
  Recipe recipe(@PathVariable long id) {
    return recipes("", null).stream()
        .filter(x -> x.id() == id)
        .findFirst()
        .orElseThrow(Rule::missing);
  }

  BigDecimal convert(long foodId, long unitId, BigDecimal n) {
    positive(n);
    var f = food(foodId);
    var u = unit(unitId);
    var base = unit(f.baseUnitId());
    need(
        f.active() && u.active() && base.active() && base.dimension().equals(u.dimension()),
        "Đơn vị không phù hợp với thực phẩm.");
    var qty = n.multiply(u.factor()).stripTrailingZeros();
    positive(qty);
    need(!base.dimension().equals("COUNT") || qty.scale() <= 0, "Số lượng đếm phải là số nguyên.");
    return qty;
  }

  @PostMapping("/admin/units")
  @ResponseStatus(CREATED)
  Object createUnit(@Valid @RequestBody Unit u) {
    return saveUnit(0, u);
  }

  @PutMapping("/admin/units/{id}")
  Object saveUnit(@PathVariable long id, @Valid @RequestBody Unit u) {
    return s.write(
        u,
        () -> {
          positive(u.factor());
          long saved = id;
          if (id == 0)
            saved =
                s.insert(
                    "insert into unit(symbol,dimension,factor,active) values (?,?,?,?)",
                    u.symbol(),
                    u.dimension(),
                    u.factor(),
                    u.active());
          else {
            var old = unit(id);
            conflict(
                old.factor().compareTo(u.factor()) == 0 && old.dimension().equals(u.dimension()),
                "Hãy tạo đơn vị mới khi đổi hệ số.");
            conflict(
                u.active() || s.count("select count(*) from food where base_unit_id=?", id) == 0,
                "Đơn vị đang được dùng.");
            db.update("update unit set symbol=?,active=? where id=?", u.symbol(), u.active(), id);
          }
          return unit(saved);
        });
  }

  @PostMapping("/admin/foods")
  @ResponseStatus(CREATED)
  Object createFood(@Valid @RequestBody Food f) {
    return saveFood(0, f);
  }

  @PutMapping("/admin/foods/{id}")
  Object saveFood(@PathVariable long id, @Valid @RequestBody Food f) {
    return s.write(
        f,
        () -> {
          var u = unit(f.baseUnitId());
          need(u.active() && u.factor().compareTo(BigDecimal.ONE) == 0, "Chọn đơn vị gốc.");
          long saved = id;
          if (id == 0)
            saved =
                s.insert(
                    "insert into food(name,category,base_unit_id,verified,active) values"
                        + " (?,?,?,?,?)",
                    f.name(),
                    f.category(),
                    f.baseUnitId(),
                    f.verified(),
                    f.active());
          else {
            conflict(food(id).baseUnitId() == f.baseUnitId(), "Không thể đổi đơn vị gốc.");
            if (!f.active())
              conflict(
                  s.count("select count(*) from stock_lot where food_id=? and archived=false", id)
                          + s.count("select count(*) from shopping_item where food_id=?", id)
                          + s.count("select count(*) from ingredient where food_id=?", id)
                      == 0,
                  "Thực phẩm đang được dùng.");
            db.update(
                "update food set name=?,category=?,verified=?,active=? where id=?",
                f.name(),
                f.category(),
                f.verified(),
                f.active(),
                id);
            db.update("delete from food_alias where food_id=?", id);
          }
          for (String a : f.aliases())
            db.update("insert into food_alias(food_id,alias) values (?,?)", saved, a);
          return food(saved);
        });
  }

  @PostMapping("/admin/recipes")
  @ResponseStatus(CREATED)
  Object createRecipe(@Valid @RequestBody Recipe r) {
    return saveRecipe(0, r);
  }

  @PutMapping("/admin/recipes/{id}")
  Object saveRecipe(@PathVariable long id, @Valid @RequestBody Recipe r) {
    return storeRecipe(id, r, null);
  }

  Object storeRecipe(long id, Recipe r, Long owner) {
    return s.write(
        r,
        () -> {
          long saved = id;
          if (id == 0)
            saved =
                s.insert(
                    "insert into recipe(name,servings,steps,published,owner_id) values (?,?,?,?,?)",
                    r.name(),
                    r.servings(),
                    r.steps(),
                    r.published(), owner);
          else {
            var old = recipe(id);
            if (s.count("select count(*) from meal where recipe_id=?", id) > 0)
              conflict(
                  old.servings() == r.servings()
                      && old.ingredients().size() == r.ingredients().size()
                      && old.ingredients().stream()
                          .allMatch(
                              a ->
                                  r.ingredients().stream()
                                      .anyMatch(
                                          b ->
                                              b.foodId() == a.foodId()
                                                  && a.qty().compareTo(b.qty()) == 0)),
                  "Công thức đã dùng. Hãy tạo bản mới để đổi định lượng.");
            db.update(
                "update recipe set name=?,servings=?,steps=?,published=? where id=?",
                r.name(),
                r.servings(),
                r.steps(),
                r.published(),
                id);
            db.update("delete from ingredient where recipe_id=?", id);
            db.update("delete from recipe_tag where recipe_id=?", id);
          }
          for (Portion p : r.ingredients()) {
            var f = food(p.foodId());
            convert(f.id(), f.baseUnitId(), p.qty());
            db.update(
                "insert into ingredient(recipe_id,food_id,qty) values (?,?,?)",
                saved,
                p.foodId(),
                p.qty());
          }
          for (String tag : r.tags())
            db.update("insert into recipe_tag(recipe_id,tag) values (?,?)", saved, tag);
          return recipe(saved);
        });
  }

  @DeleteMapping("/admin/{type}/{id}")
  @ResponseStatus(NO_CONTENT)
  void delete(@PathVariable String type, @PathVariable long id) {
    s.write(
        id,
        () -> {
          String table =
              switch (type) {
                case "units" -> "unit";
                case "foods" -> "food";
                case "recipes" -> "recipe";
                default -> throw missing();
              };
          if (type.equals("foods")) db.update("delete from food_alias where food_id=?", id);
          if (type.equals("recipes")) {
            recipe(id);
            db.update("delete from ingredient where recipe_id=?", id);
            db.update("delete from recipe_tag where recipe_id=?", id);
          }
          if (db.update("delete from " + table + " where id=?", id) == 0) throw missing();
          return true;
        });
  }
}
