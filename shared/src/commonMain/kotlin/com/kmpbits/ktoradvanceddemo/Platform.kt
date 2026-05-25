package com.kmpbits.ktoradvanceddemo

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform