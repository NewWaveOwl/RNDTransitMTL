// Load IANA rules before shared code restores trips and evaluates Toronto-local completion times.
config.entry.main.unshift("@js-joda/timezone");
