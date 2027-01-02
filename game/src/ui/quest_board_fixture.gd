extends RefCounted
## Local preview of contracts/quest-board/v1.md. No post represents a live action.

const PAGE_SIZE := 6
const POSTS := [
	["well", "expedition", "Ossuary Well", "Giếng Hài Cốt"],
	["lanterns", "event", "Lantern night", "Đêm đèn Hội Quán"],
	["oath", "bounty", "Oathbreaker", "Kẻ bỏ lời thề"],
	["well_party", "recruitment", "Company for the Well", "Tìm đội xuống Giếng Hài Cốt"],
	["survey", "expedition", "Survey the Pillared Hall", "Khảo sát Sảnh Cột"],
	["yard", "notice", "East practice yard", "Lối vào sân tập phía đông"],
	["tide", "expedition", "Below the tide marks", "Dấu triều dưới hang"],
	["tide_party", "recruitment", "Tidecaves company", "Tìm đội đi Hang Triều"],
	["drill", "event", "Rescue drill", "Buổi tập cứu viện"],
	["deserter", "bounty", "Deserter's trail", "Dấu vết kẻ đào ngũ"],
	["supplies", "notice", "Supply counter moved", "Quầy vật tư dời chỗ"],
	["fair", "event", "Sanctuary fair", "Chợ phiên Sanctuary"],
	["rescue", "expedition", "Rescue company", "Đội cứu viện"],
	["thief", "bounty", "Hallway thief", "Kẻ cướp hành lang đá"],
	["survey_party", "recruitment", "Survey with a guide", "Khảo sát cùng người dẫn đường"],
	["stories", "event", "Tidecaves tales", "Chuyện kể từ Hang Triều"],
	["gate", "notice", "South gate lanterns repaired", "Đèn cổng nam đã sửa"],
	["rescue_party", "recruitment", "Evening rescue company", "Tổ cứu viện ca tối"],
]

const EXPEDITIONS := {
	"well": ["Hard", "Khó", 60, 75, 42, 3, "Clear two root nests before facing Root-Mother.", "Dọn hai ổ rễ trước khi đối đầu Root-Mother."],
	"survey": ["Easy", "Dễ", 20, 30, 12, 1, "Record the root marks in the Pillared Hall.", "Ghi lại dấu rễ ở Sảnh Cột."],
	"tide": ["Medium", "Vừa", 30, 45, 24, 2, "Read the tide marks and return via the dry passage.", "Đọc dấu triều rồi rút qua lối còn khô."],
	"rescue": ["Hard", "Khó", 25, 40, 18, 0, "Open a route to the rescue camp together.", "Phối hợp mở đường tới trại cứu viện."],
}

var revision := "preview-1"


func page(kind: String, locale: String, cursor: String) -> Dictionary:
	var posts: Array[Dictionary] = []
	for row: Array in POSTS:
		if kind == "all" or row[1] == kind:
			posts.append(_summary(row, locale))
	var offset := int(cursor)
	var end := mini(offset + PAGE_SIZE, posts.size())
	return {"revision": revision, "page": offset / PAGE_SIZE + 1, "total": posts.size(),
		"previous_cursor": str(offset - PAGE_SIZE) if offset > 0 else null,
		"next_cursor": str(end) if end < posts.size() else null, "posts": posts.slice(offset, end)}


func post(id: String, locale: String) -> Dictionary:
	for row: Array in POSTS:
		if row[0] == id:
			var detail := _summary(row, locale)
			detail.merge(_detail(row, locale))
			return detail
	return {}


func _summary(row: Array, locale: String) -> Dictionary:
	return {"id": row[0], "kind": row[1], "title": row[3] if locale == "vi" else row[2],
		"summary": _detail(row, locale)["summary"], "status": "open"}


func _detail(row: Array, locale: String) -> Dictionary:
	var vi := locale == "vi"
	var facts: Array[Dictionary] = []
	var body := ""
	var summary := ""
	match row[1]:
		"expedition":
			var entry: Array = EXPEDITIONS[row[0]]
			var difficulty: String = entry[1 if vi else 0]
			var duration := ("%d–%d phút" if vi else "%d–%d min") % [entry[2], entry[3]]
			summary = difficulty + " · " + duration
			body = entry[7 if vi else 6]
			facts = [
				_fact("difficulty", "Độ khó" if vi else "Difficulty", difficulty),
				_fact("duration", "Thời lượng" if vi else "Duration", duration),
				_fact("reward", "Thưởng hoàn tất" if vi else "Completion reward", ("%d vàng" if vi else "%d gold") % entry[4]),
				_fact("partial_reward", "Rút sớm" if vi else "Partial extraction",
					"Chiến lợi phẩm đã bảo toàn" if vi else "Secured loot"),
				_fact("minimum_players", "Người chơi tối thiểu" if vi else "Minimum players",
					("1 solo / 2 co-op" if entry[5] > 0 else "2 co-op")),
				_fact("minimum_ready_characters", "Nhân vật sẵn sàng tối thiểu" if vi else "Minimum ready characters",
					("%d solo / 4 co-op" % entry[5]) if entry[5] > 0 else "4 co-op"),
				_fact("hazards", "Nguy cơ đã biết" if vi else "Known hazards",
					"Hao ánh sáng, tuần tra" if vi else "Light loss, patrols"),
				_fact("survival_risk", "Cơ hội rút sống" if vi else "Survival estimate",
					"Chưa đủ dữ liệu" if vi else "Insufficient data"),
			]
		"event":
			summary = "20:00 · " + ("Hội Quán" if vi else "Guild Hall")
			body = "Gặp các đội thám hiểm bên lò sưởi." if vi else "Meet the other companies by the hearth."
			facts = [_fact("starts_at", "Giờ máy chủ" if vi else "Server time", "20:00"),
				_fact("venue", "Địa điểm" if vi else "Venue", "Hội Quán" if vi else "Guild Hall"),
				_fact("capacity", "Sức chứa" if vi else "Capacity", "12")]
		"recruitment":
			summary = "Còn 1 chỗ · 21:00" if vi else "1 seat left · 21:00"
			body = "Tìm thêm một người điều khiển hai nhân vật." if vi else "One player needed to bring two characters."
			facts = [_fact("contract", "Khế ước" if vi else "Contract", row[3] if vi else row[2]),
				_fact("open_seats", "Chỗ trống" if vi else "Open seats", "1/2"),
				_fact("departure", "Giờ dự kiến" if vi else "Departure", "21:00")]
		"bounty":
			summary = "Thưởng 18 vàng" if vi else "18 gold reward"
			body = "Nhận truy nã tại khu vực săn chỉ định." if vi else "A bounty for the designated hunt area."
			facts = [_fact("target", "Mục tiêu" if vi else "Target", row[3] if vi else row[2]),
				_fact("area", "Khu vực" if vi else "Area", "Ancient Ruins"),
				_fact("reward", "Tiền thưởng" if vi else "Reward", "18 vàng" if vi else "18 gold"),
				_fact("deadline", "Hạn nhận" if vi else "Deadline", "22:00")]
		"notice":
			summary = "Tin từ Hội Quán" if vi else "Guild Hall notice"
			body = row[3] if vi else row[2]
			facts = [_fact("publisher", "Người đăng" if vi else "Publisher", "Thư ký" if vi else "Registrar"),
				_fact("scope", "Phạm vi" if vi else "Scope", "Sanctuary")]
	return {"summary": summary, "body": body, "facts": facts, "subject_id": "preview:" + row[0]}


func _fact(key: String, label: String, value: String) -> Dictionary:
	return {"key": key, "label": label, "value": value}
