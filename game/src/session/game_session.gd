@abstract
class_name GameSession
extends Node
## Common presentation boundary. Send an envelope and await a transport result.
## Success contains "response" (the authoritative JSON object, including rule errors).
## Transport failures contain "transport_error" and never synthesize a rule result.


@abstract func exchange(envelope: Dictionary) -> Dictionary
