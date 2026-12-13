import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Resolves feed ownership and limits alerts to the affected legs of each OTP journey. */
final class JourneyRealtime {
    private JourneyRealtime() {}

    static Set<String> itineraryFeeds(JsonNode result) {
        Set<String> feeds = new HashSet<>();
        for (JsonNode edge : result.path("data").path("planConnection").path("edges"))
            feeds.addAll(legFeeds(edge.path("node")));
        return feeds;
    }

    static Set<String> legFeeds(JsonNode itinerary) {
        Set<String> feeds = new HashSet<>();
        for (JsonNode leg : itinerary.path("legs")) if (leg.path("route").isObject()) feeds.add(legFeed(leg));
        return feeds;
    }

    static String legFeed(JsonNode leg) {
        String id = leg.path("route").path("gtfsId").asText();
        int separator = id.indexOf(':');
        if (separator > 0) return id.substring(0, separator);
        return leg.path("mode").asText().equals("RAIL") ? ExoRealtimeFeed.ID : "STM";
    }

    /** OTP attaches route+direction alerts to Pattern rather than Leg. Keep that exact scope. */
    static void mapJourneyAlerts(ObjectNode result, boolean usable) {
        mapJourneyAlerts(result, leg -> usable);
    }

    static void mapJourneyAlerts(ObjectNode result, Predicate<JsonNode> isUsable) {
        for (JsonNode edge : result.path("data").path("planConnection").path("edges")) {
            for (JsonNode value : edge.path("node").path("legs")) {
                if (!(value instanceof ObjectNode leg)) continue;
                boolean usable = isUsable.test(leg);
                var matches = new LinkedHashMap<String, JsonNode>();
                JsonNode pattern = leg.path("trip").path("pattern");
                if (usable) {
                    for (JsonNode candidates : List.of(leg.path("alerts"), pattern.path("alerts"))) {
                        for (JsonNode alert : candidates) {
                            if (alertActiveDuringLeg(alert, leg)) {
                                String identity = alert.hasNonNull("alertHash") ? alert.path("alertHash").asText()
                                    : alert.path("alertHeaderText").asText() + "\n" + alert.path("alertDescriptionText").asText();
                                matches.putIfAbsent(identity, alert);
                            }
                        }
                    }
                }
                var alerts = leg.putArray("alerts");
                matches.values().forEach(alerts::add);
                if (!usable && pattern instanceof ObjectNode object) object.putArray("alerts");
            }
        }
    }

    static boolean alertActiveDuringLeg(JsonNode alert, JsonNode leg) {
        JsonNode periods = alert.path("activityPeriods");
        if (!periods.isArray()) return false; // Validity must be requested, never guessed.
        if (periods.isEmpty()) return true; // GTFS-RT: no periods means always active.
        try {
            var start = OffsetDateTime.parse(leg.path("start").path("scheduledTime").asText()).toInstant();
            var end = OffsetDateTime.parse(leg.path("end").path("scheduledTime").asText()).toInstant();
            for (JsonNode period : periods) {
                boolean beginsBeforeEnd = !period.hasNonNull("start") ||
                    OffsetDateTime.parse(period.path("start").asText()).toInstant().isBefore(end);
                boolean endsAfterStart = !period.hasNonNull("end") ||
                    OffsetDateTime.parse(period.path("end").asText()).toInstant().isAfter(start);
                if (beginsBeforeEnd && endsAfterStart) return true;
            }
        } catch (java.time.DateTimeException ignored) { }
        return false;
    }
}
