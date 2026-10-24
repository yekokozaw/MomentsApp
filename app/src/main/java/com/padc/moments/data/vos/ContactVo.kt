package com.padc.moments.data.vos

data class ContactVo(
    var showTelegram : Boolean = false,
    var phoneNumber : String = "",
    var telegram : String = "",
    var viberNumber : String = "",
    var message : String = "",
    var contactPhone : String = "",
    var bannerImage: String = ""
)
