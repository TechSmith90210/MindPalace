package com.mindpalace.app.domain.auth

import kotlin.random.Random

private val adjectives =
    listOf("quiet", "bright", "curious", "gentle", "clever", "calm", "bold", "lucky")
private val nouns =
    listOf("otter", "falcon", "maple", "comet", "river", "fox", "lantern", "sparrow")

/** Used when the online name service cannot be reached. */
fun fallbackUsername(random: Random = Random.Default): String =
    adjectives.random(random) + nouns.random(random) + random.nextInt(100, 1000)
