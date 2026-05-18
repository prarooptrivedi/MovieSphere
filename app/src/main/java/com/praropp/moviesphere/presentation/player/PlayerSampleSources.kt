package com.praropp.moviesphere.presentation.player

object PlayerSampleSources {
    // Tears of Steel (Blender Foundation, CC-licensed open-source movie).
    // Unified Streaming public demo HLS: multi-bitrate video, multiple audio
    // renditions, and multiple subtitle renditions.
    const val HLS_URL =
        "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"

    // Google IMA sample VMAP tag — "Pre-, Mid-, and Post-rolls, Ad Pods".
    // sample_ar=premidpostpod returns pre-roll + multiple mid-roll pods + post-roll
    // cue points, so the yellow ad-cue dots on the seek bar are spread across the
    // timeline (not just a single mid-roll) and the IMA SDK will fire each break
    // as the playhead crosses it.
    const val VMAP_AD_TAG =
        "https://pubads.g.doubleclick.net/gampad/ads?iu=/21775744923/external/" +
            "vmap_ad_samples&sz=640x480&cust_params=sample_ar%3Dpremidpostpod&" +
            "ciu_szs=300x250&gdfp_req=1&ad_rule=1&output=vmap&unviewed_position_start=1&" +
            "env=vp&impl=s&cmsid=496&vid=short_onecue&correlator="

    val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
}
