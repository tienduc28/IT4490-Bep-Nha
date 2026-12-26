package vn.bepnha;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static vn.bepnha.Recommendations.*;
import static vn.bepnha.Rule.*;
import static vn.bepnha.ShortageCalculator.*;

import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;

class KitchenTest {
  final LocalDate day = LocalDate.of(2026, 10, 12);
  final ShortageCalculator calc = new ShortageCalculator();

  Catalog.Recipe recipe(int qty) {
    return new Catalog.Recipe(
        1L,
        "Trứng",
        2,
        "Nấu",
        List.of("Nhanh"),
        List.of(new Catalog.Portion(1, BigDecimal.valueOf(qty))),
        true);
  }

  Inventory.Lot lot(int qty, int days) {
    return new Inventory.Lot(1, 1, BigDecimal.valueOf(qty), day.plusDays(days), "Tủ", 1);
  }

  @Test
  void reserveOnlyOnce() {
    var n =
        calc.calculate(
                List.of(new Serving(recipe(3), 2), new Serving(recipe(2), 2)),
                List.of(lot(1, -1), lot(2, 3)),
                day,
                Set.of(1L))
            .getFirst();
    assertEquals(3, n.missing().intValueExact());
    assertEquals(2, n.available().intValueExact());
  }

  @Test
  void roundCountUp() {
    assertEquals(
        2,
        calc.calculate(List.of(new Serving(recipe(3), 1)), List.of(), day, Set.of(1L))
            .getFirst()
            .required()
            .intValueExact());
  }

  @Test
  void exactExpiryUsable() {
    assertEquals(
        0,
        calc.calculate(List.of(new Serving(recipe(1), 2)), List.of(lot(2, 0)), day, Set.of(1L))
            .getFirst()
            .missing()
            .signum());
  }

  @Test
  void allergies() {
    assertFalse(
        Recommendations.eligible(recipe(2), new Query(day, 2, List.of(1L), List.of()), Set.of(1L)));
    assertFalse(
        Recommendations.eligible(recipe(2), new Query(day, 2, List.of(5L), List.of()), Set.of()));
    assertFalse(
        Recommendations.eligible(
            recipe(2), new Query(day, 2, List.of(), List.of("Chay")), Set.of(1L)));
  }

  @Test
  void noMeals() {
    assertTrue(calc.calculate(List.of(), List.of(lot(5, 2)), day, Set.of()).isEmpty());
  }

  @Test
  void sumUsableLots() {
    var stock =
        List.of(
            lot(1, 0),
            new Inventory.Lot(2, 1, BigDecimal.valueOf(2), day.plusDays(4), "Tủ", 1),
            new Inventory.Lot(3, 2, BigDecimal.TEN, day, "Tủ", 1));
    var n = calc.calculate(List.of(new Serving(recipe(4), 2)), stock, day, Set.of(1L)).getFirst();
    assertEquals(3, n.available().intValueExact());
    assertEquals(1, n.missing().intValueExact());
  }

  @Test
  void fractionalMass() {
    var n = calc.calculate(List.of(new Serving(recipe(3), 1)), List.of(), day, Set.of()).getFirst();
    assertEquals(0, new BigDecimal("1.500").compareTo(n.required()));
  }

  @Test
  void noCandidateSkipsAi() {
    var ai = mock(GeminiAdapter.class);
    var result = new Recommendations(null, ai, new LocalRanker()).rank(List.of(), Map.of());
    verifyNoInteractions(ai);
    assertEquals("LOCAL", result.source());
    assertTrue(result.picks().isEmpty());
  }

  @Test
  void rankByExpiryThenShortageThenId() {
    var options =
        List.of(
            new Candidate(4, "D", 0, 0, List.of()),
            new Candidate(3, "C", 1, 2, List.of()),
            new Candidate(2, "B", 1, 1, List.of()),
            new Candidate(1, "A", 1, 1, List.of()));
    assertEquals(List.of(1L, 2L, 3L, 4L), new LocalRanker().rank(options));
  }

  @Test
  void malformedResponseFallsBack() throws Exception {
    var ai = mock(GeminiAdapter.class);
    var options = List.of(new Candidate(1, "A", 0, 0, List.of()));
    var valid = new Pick(1, "A", List.of());
    when(ai.rank(options)).thenThrow(new java.io.IOException("invalid response"));
    var result = new Recommendations(null, ai, new LocalRanker()).rank(options, Map.of(1L, valid));
    assertEquals("LOCAL", result.source());
    assertEquals(List.of(valid), result.picks());
  }

  @Test
  void unpublishedNeverRecommended() {
    var r = recipe(2);
    var draft =
        new Catalog.Recipe(
            r.id(), r.name(), r.servings(), r.steps(), r.tags(), r.ingredients(), false);
    assertFalse(
        Recommendations.eligible(draft, new Query(day, 2, List.of(), List.of()), Set.of(1L)));
  }

  @Test
  void fallbackAndValidate() throws Exception {
    var ai = mock(GeminiAdapter.class);
    var facade = new Recommendations(null, ai, new LocalRanker());
    var opts =
        List.of(new Candidate(1, "A", 0, 0, List.of()), new Candidate(2, "B", 1, 1, List.of()));
    var picks = Map.of(1L, new Pick(1, "A", List.of()), 2L, new Pick(2, "B", List.of()));
    when(ai.rank(opts))
        .thenThrow(new java.net.http.HttpTimeoutException("timeout"))
        .thenReturn(List.of(42L))
        .thenReturn(List.of(42L, 1L, 1L));
    assertEquals(2, facade.rank(opts, picks).picks().getFirst().recipeId());
    assertEquals("LOCAL", facade.rank(opts, picks).source());
    var ok = facade.rank(opts, picks);
    assertEquals("GEMINI", ok.source());
    assertEquals(List.of(picks.get(1L)), ok.picks());
  }
}
