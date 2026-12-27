package com.mindpalace.app.domain.auth

const val SHORTEST_NAME = 2
const val SHORTEST_PASSWORD = 8

/** The name to use in a question. Null when it is too long to fit there. */
fun firstName(name: String): String? =
    name.trim().substringBefore(' ').takeIf { it.length in 1..14 }
