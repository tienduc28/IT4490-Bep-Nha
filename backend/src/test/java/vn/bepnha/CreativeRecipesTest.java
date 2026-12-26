package vn.bepnha;

import static org.junit.jupiter.api.Assertions.*;
import static vn.bepnha.CreativeRecipes.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreativeRecipesTest {
  final LocalDate day = LocalDate.of(2026, 12, 25);
  final Request request = new Request(day, 4, List.of(1L), List.of("Món cũ"));
  final List<Supply> stock = List.of(new Supply(14, "Chuối", "quả", BigDecimal.valueOf(4), true));

  @Test
  void combinesOnlyAllowedUsableLots() {
    var lots = List.of(
        new Inventory.Lot(1,14,BigDecimal.ONE,day,"",0),
        new Inventory.Lot(2,14,BigDecimal.TEN,day.minusDays(1),"",0),
        new Inventory.Lot(3,1,BigDecimal.TEN,day,"",0),
        new Inventory.Lot(4,14,BigDecimal.valueOf(3),day.plusDays(2),"",0));
    var foods = List.of(new Catalog.Food(14L,"Chuối","Fruit",5,List.of(),true,true),
        new Catalog.Food(1L,"Trứng","Egg",5,List.of(),true,true));
    var units = List.of(new Catalog.Unit(5L,"quả","COUNT",BigDecimal.ONE,true));
    assertEquals(stock, supplies(request,lots,foods,units));
    assertThrows(Rule.class, () -> supplies(request,List.of(),foods,units));
  }

  Catalog.Recipe parseResult(String name, String items) throws Exception {
    var raw = new ObjectMapper().readTree("""
        {"name":"%s","steps":"Bóc vỏ, cắt lát.","ingredients":[%s]}
        """.formatted(name, items));
    return parse(raw,request,stock);
  }

  @Test
  void keepsServingsAndTotalQuantities() throws Exception {
    var r = parseResult("Chuối cắt lát","{\"foodId\":14,\"qty\":4}");
    assertEquals(4,r.servings());
    assertEquals(4,r.ingredients().getFirst().qty().intValueExact());
    assertNull(r.id());
  }

  @Test
  void rejectsMalformedOrInfeasibleAnswers() {
    for (String qty : List.of("0","-1","5","1.5","null","\"2\""))
      assertThrows(Rule.class, () -> parseResult("Món mới","{\"foodId\":14,\"qty\":"+qty+"}"));
    String item = "{\"foodId\":14,\"qty\":1}";
    assertThrows(Rule.class, () -> parseResult("Món mới",item+","+item));
    assertThrows(Rule.class, () -> parseResult("Món mới","{\"foodId\":1,\"qty\":1}"));
    assertThrows(Rule.class, () -> parseResult("Món cũ",item));
    assertThrows(Rule.class, () -> parseResult("Món mới",""));
  }
}
