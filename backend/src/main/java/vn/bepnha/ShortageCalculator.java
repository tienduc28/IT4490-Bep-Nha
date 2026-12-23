package vn.bepnha;

import static vn.bepnha.Rule.*;

import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.*;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

@Component
class ShortageCalculator {
  record Need(long foodId, BigDecimal required, BigDecimal available, BigDecimal missing) {}

  record Serving(Catalog.Recipe recipe, int count) {}

  // Tính nhu cầu gộp theo ngày. Không trừ cùng một lô cho hai món khác nhau.
  List<Need> calculate(
      List<Serving> meals, List<Inventory.Lot> lots, LocalDate day, Set<Long> counted) {
    Map<Long, BigDecimal> required = new TreeMap<>(), available = new HashMap<>();
    for (var m : meals)
      for (var p : m.recipe().ingredients()) {
        var amount =
            p.qty()
                .multiply(BigDecimal.valueOf(m.count()))
                .divide(
                    BigDecimal.valueOf(m.recipe().servings()),
                    counted.contains(p.foodId()) ? 0 : 3,
                    RoundingMode.CEILING);
        required.merge(p.foodId(), amount, BigDecimal::add);
      }
    for (var l : lots)
      if (!l.expiry().isBefore(day)) available.merge(l.foodId(), l.remaining(), BigDecimal::add);
    return required.entrySet().stream()
        .map(
            e -> {
              var have = available.getOrDefault(e.getKey(), BigDecimal.ZERO);
              return new Need(
                  e.getKey(), e.getValue(), have, e.getValue().subtract(have).max(BigDecimal.ZERO));
            })
        .toList();
  }
}
