package quiz;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

/** Page smoke tests. No model is called. */
@QuarkusTest
class QuizResourceTest {

    @Test
    void homeShowsFirstStepAndAllSixInTheNav() {
        given().when().get("/").then().statusCode(200)
                .body(containsString("Pub Quiz Master"))
                .body(containsString("Sequence"))
                .body(containsString("Our own Planner"));
    }

    @Test
    void everyStepHasItsOwnPage() {
        for (String id : new String[]{"sequence", "parallel-mapper", "loop", "supervisor", "goal-oriented", "planner"}) {
            given().when().get("/steps/" + id).then().statusCode(200).body(containsString("Ring the bell and run it"));
        }
    }

    @Test
    void unknownStepIsNotFound() {
        given().when().get("/steps/nope").then().statusCode(404);
    }
}
