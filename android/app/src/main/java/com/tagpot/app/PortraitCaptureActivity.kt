package com.tagpot.app

import com.journeyapps.barcodescanner.CaptureActivity

/** 扫码界面固定竖屏（库自带的 CaptureActivity 在清单里是 sensorLandscape）。 */
class PortraitCaptureActivity : CaptureActivity()
