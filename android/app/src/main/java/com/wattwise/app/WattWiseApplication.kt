package com.wattwise.app

import android.app.Application
import com.wattwise.app.ai.NetworkChecker
import com.wattwise.app.ai.WattWiseGeminiClient
import com.wattwise.app.data.local.SessionDataStore
import com.wattwise.app.data.local.database.WattWiseDatabase
import com.wattwise.app.data.repository.WattWiseRepository
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.scanner.MeterOcrProcessor

class WattWiseApplication : Application() {
    lateinit var database: WattWiseDatabase
        private set
    lateinit var sessionDataStore: SessionDataStore
        private set
    lateinit var repository: WattWiseRepository
        private set
    lateinit var networkChecker: NetworkChecker
        private set
    lateinit var geminiClient: WattWiseGeminiClient
        private set
    lateinit var ocrProcessor: MeterOcrProcessor
        private set
    val calculateBillUseCase: CalculateBillUseCase by lazy { CalculateBillUseCase() }

    override fun onCreate() {
        super.onCreate()
        database = WattWiseDatabase.getInstance(this)
        sessionDataStore = SessionDataStore(this)
        repository = WattWiseRepository(database, sessionDataStore)
        networkChecker = NetworkChecker(this)
        geminiClient = WattWiseGeminiClient(networkChecker)
        ocrProcessor = MeterOcrProcessor(this)
    }
}
