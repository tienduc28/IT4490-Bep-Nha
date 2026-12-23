package vn.bepnha;

import static vn.bepnha.Rule.*;
import static vn.bepnha.Security.uid;
import static vn.bepnha.ShortageCalculator.*;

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
@RequestMapping("/api/v1/plans")
class Planning {
  final Store s;
  final JdbcTemplate db;
  final Shopping shop;
  final Catalog catalog;
  final ShortageCalculator calculator;

  Planning(Store s, Shopping shop, ShortageCalculator calculator) {
    this.s = s;
    db = s.db;
    this.shop = shop;
    catalog = shop.stock.catalog;
    this.calculator = calculator;
  }

  record Choice(
      @NotNull @Pattern(regexp = "AM|NOON|PM") String slot,
      long recipeId,
      @Positive int servings) {}

  record Draft(@NotNull List<@NotNull @Valid Choice> choices, String previewId) {}

  record Meal(long id, String slot, long recipeId, int servings, boolean cooked) {}

  record Plan(LocalDate day, int version, List<Meal> meals) {}

  record Preview(List<Need> needs, String previewId) {}

  record Confirmed(Plan plan, Shopping.Basket list, List<Need> needs) {}

  @GetMapping("/{day}")
  Plan read(@PathVariable LocalDate day) {
    var vs =
        db.queryForList(
            "select version from day_plan where owner_id=? and plan_day=?",
            Integer.class,
            uid(),
            day);
    var meals =
        db.query(
            "select m.* from meal m join day_plan p on m.plan_id=p.id where owner_id=? and"
                + " plan_day=? order by slot,m.id",
            (r, i) ->
                new Meal(
                    r.getLong("id"),
                    r.getString("slot"),
                    r.getLong("recipe_id"),
                    r.getInt("servings"),
                    r.getBoolean("cooked")),
            uid(),
            day);
    return new Plan(day, vs.isEmpty() ? 0 : vs.getFirst(), meals);
  }

  Set<Long> counted() {
    return new HashSet<>(
        db.queryForList(
            "select f.id from food f join unit u on u.id=f.base_unit_id where u.dimension='COUNT'",
            Long.class));
  }

  @PostMapping("/{day}/preview")
  Preview preview(@PathVariable LocalDate day, @Valid @RequestBody Draft draft) {
    var meals = new ArrayList<Serving>();
    var seen = new HashSet<String>();
    for (var c : draft.choices()) {
      need(seen.add(c.slot() + c.recipeId()), "Món đã có trong bữa này. Hãy sửa khẩu phần.");
      var r = catalog.recipe(c.recipeId());
      need(r.published(), "Món chưa công bố.");
      meals.add(new Serving(r, c.servings()));
    }
    var lots = shop.stock.owned();
    var needs = calculator.calculate(meals, lots, day, counted());
    return new Preview(needs, Store.hash(s.json(List.of(day, draft.choices(), needs, lots))));
  }

  @PutMapping("/{day}")
  Object confirm(@PathVariable LocalDate day, @Valid @RequestBody Draft draft) {
    return s.write(
        draft,
        () -> {
          var old = read(day);
          s.check(old.version());
          var preview = preview(day, draft);
          conflict(
              preview.previewId().equals(draft.previewId()),
              "Kho vừa thay đổi, hãy xem lại thực đơn.");
          db.update(
              "insert into day_plan(owner_id,plan_day,version) values(?,?,1) on duplicate key"
                  + " update version=version+1",
              uid(),
              day);
          long id =
              db.queryForObject(
                  "select id from day_plan where owner_id=? and plan_day=?",
                  Long.class,
                  uid(),
                  day);
          db.update("delete from meal where plan_id=? and not cooked", id);
          for (var c : draft.choices())
            db.update(
                "insert into meal(plan_id,slot,recipe_id,servings,cooked) values(?,?,?,?,false)",
                id,
                c.slot(),
                c.recipeId(),
                c.servings());
          var list = shop.replace(day, preview.needs());
          return new Confirmed(read(day), list, preview.needs());
        });
  }
}
