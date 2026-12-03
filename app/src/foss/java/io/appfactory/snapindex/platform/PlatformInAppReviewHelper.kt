package io.appfactory.snapindex.platform

import android.app.Activity

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) = Unit
}
