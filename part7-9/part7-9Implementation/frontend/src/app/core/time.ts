import { Temporal } from "@js-temporal/polyfill";
export const localZone = () => Intl.DateTimeFormat().resolvedOptions().timeZone;
export function wallTime(
  value: string,
  zone: string,
  disambiguation: "reject" | "earlier" | "later" = "reject",
) {
  const plain = Temporal.PlainDateTime.from(value);
  const zoned = plain.toZonedDateTime(zone, { disambiguation });
  if (!zoned.toPlainDateTime().equals(plain))
    throw new Error(
      "This local time does not exist because the clocks change. Choose another time.",
    );
  return zoned.toInstant().toString();
}
export function localInput(value: string | null, zone: string) {
  return value
    ? Temporal.Instant.from(value)
        .toZonedDateTimeISO(zone)
        .toPlainDateTime()
        .toString({ smallestUnit: "minute" })
    : "";
}
