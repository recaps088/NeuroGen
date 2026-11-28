package com.vimalchaudhary07.neurogenai.domain

object CrisisResponseProvider {
    // India: https://telemanas.mohfw.gov.in/ and https://www.india.gov.in/directory/helpline
    const val INDIA_EMERGENCY = "112"
    const val INDIA_SUPPORT = "14416"
    val message = """
        I'm sorry things feel so painful right now. Your safety matters, and you deserve support from a real person.

        If you might hurt yourself or are in immediate danger, contact local emergency services now or go to the nearest emergency department. If possible, stay with someone you trust.

        India emergency services: $INDIA_EMERGENCY
        India Tele-MANAS mental health support: $INDIA_SUPPORT
        Outside India: contact your local emergency number. For other support lines, see findahelpline.com when online.

        NeuroGen is not a therapist or emergency service.
    """.trimIndent()
}
