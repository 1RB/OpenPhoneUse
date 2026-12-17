package com.phoneuse.cards

import com.phoneuse.i18n.tr

/** The digest card groups this app names itself; [id] is the stable name. */
enum class DigestBucket(val id: String) {
    REPLY("reply"),
    MONEY("money"),
    ARRIVAL("arrival"),
    OTHER("other"),
    ;

    fun label(): String = when (this) {
        REPLY -> tr("Needs a reply", "답장 필요")
        MONEY -> tr("Money", "돈")
        ARRIVAL -> tr("Parcels", "택배")
        OTHER -> tr("Everything else", "나머지")
    }

    companion object {
        fun of(id: String?): DigestBucket? = entries.firstOrNull { it.id == id }
    }
}

/** Where a parcel is, as a parcel card shows it. */
enum class ParcelStage(val wire: String) {
    RECEIVED("received"),
    IN_TRANSIT("in_transit"),
    ACTION_NEEDED("action_needed"),
    OUT_FOR_DELIVERY("out_for_delivery"),
    PICKUP_READY("pickup_ready"),
    DELIVERED("delivered"),
    RETURNING("returning"),
    ;

    fun label(): String = when (this) {
        RECEIVED -> tr("Received", "접수")
        IN_TRANSIT -> tr("In transit", "이동 중")
        ACTION_NEEDED -> tr("Action needed", "확인 필요")
        OUT_FOR_DELIVERY -> tr("Out for delivery", "배송 출발")
        PICKUP_READY -> tr("Ready for pickup", "찾아가기")
        DELIVERED -> tr("Delivered", "도착")
        RETURNING -> tr("Returning", "반품 중")
    }

    companion object {
        fun of(wire: String?): ParcelStage? = entries.firstOrNull { it.wire == wire }
    }
}
