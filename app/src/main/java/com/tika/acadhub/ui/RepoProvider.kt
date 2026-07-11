package com.tika.acadhub.ui

import android.content.Context
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.core.Session
import com.tika.acadhub.jwxt.JwxtRepository

/** 三个功能页共用同一套 Session/Cache 构造 Repository。 */
fun repositoryOf(ctx: Context): JwxtRepository =
    JwxtRepository(Session.get(ctx), JwxtCache.get(ctx))
