package ro.fils.recruitment.shared;
import java.time.*;import java.time.format.DateTimeFormatter;import java.util.Locale;
public final class DisplayTime {private DisplayTime(){}public static String format(Instant instant,String zone){return DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm",Locale.ENGLISH).format(instant.atZone(ZoneId.of(zone)))+" ("+zone+")";}}
