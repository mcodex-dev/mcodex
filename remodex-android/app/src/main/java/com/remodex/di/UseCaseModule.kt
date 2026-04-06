package com.remodex.di

import com.remodex.domain.repository.AuthRepository
import com.remodex.domain.repository.BillingRepository
import com.remodex.domain.repository.GitRepository
import com.remodex.domain.repository.MessageRepository
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.repository.SessionRepository
import com.remodex.domain.repository.SettingsRepository
import com.remodex.domain.repository.ThreadRepository
import com.remodex.domain.usecase.AddMessageUseCase
import com.remodex.domain.usecase.CheckEntitlementsUseCase
import com.remodex.domain.usecase.CompleteOnboardingUseCase
import com.remodex.domain.usecase.CreateThreadUseCase
import com.remodex.domain.usecase.ExecuteGitActionUseCase
import com.remodex.domain.usecase.FetchBillingOfferingsUseCase
import com.remodex.domain.usecase.GetGitStatusUseCase
import com.remodex.domain.usecase.GetThreadUseCase
import com.remodex.domain.usecase.ObserveBillingStateUseCase
import com.remodex.domain.usecase.ObserveMessagesUseCase
import com.remodex.domain.usecase.ObserveSessionStateUseCase
import com.remodex.domain.usecase.ObserveSettingsUseCase
import com.remodex.domain.usecase.ObserveThreadsUseCase
import com.remodex.domain.usecase.PairWithQrCodeUseCase
import com.remodex.domain.usecase.PurchaseBillingPackageUseCase
import com.remodex.domain.usecase.RestoreBillingPurchasesUseCase
import com.remodex.domain.usecase.ResumeSessionUseCase
import com.remodex.domain.usecase.SendMessageUseCase
import com.remodex.domain.usecase.StopTurnUseCase
import com.remodex.domain.usecase.UpdateSettingsUseCase
import com.remodex.domain.usecase.ValidatePairingQrUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
object UseCaseModule {

    @Provides
    fun provideAddMessageUseCase(messageRepository: MessageRepository): AddMessageUseCase =
        AddMessageUseCase(messageRepository)

    @Provides
    fun provideCheckEntitlementsUseCase(billingRepository: BillingRepository): CheckEntitlementsUseCase =
        CheckEntitlementsUseCase(billingRepository)

    @Provides
    fun provideCompleteOnboardingUseCase(settingsRepository: SettingsRepository): CompleteOnboardingUseCase =
        CompleteOnboardingUseCase(settingsRepository)

    @Provides
    fun provideCreateThreadUseCase(threadRepository: ThreadRepository): CreateThreadUseCase =
        CreateThreadUseCase(threadRepository)

    @Provides
    fun provideExecuteGitActionUseCase(gitRepository: GitRepository): ExecuteGitActionUseCase =
        ExecuteGitActionUseCase(gitRepository)

    @Provides
    fun provideFetchBillingOfferingsUseCase(billingRepository: BillingRepository): FetchBillingOfferingsUseCase =
        FetchBillingOfferingsUseCase(billingRepository)

    @Provides
    fun provideGetGitStatusUseCase(gitRepository: GitRepository): GetGitStatusUseCase =
        GetGitStatusUseCase(gitRepository)

    @Provides
    fun provideGetThreadUseCase(threadRepository: ThreadRepository): GetThreadUseCase =
        GetThreadUseCase(threadRepository)

    @Provides
    fun provideObserveBillingStateUseCase(billingRepository: BillingRepository): ObserveBillingStateUseCase =
        ObserveBillingStateUseCase(billingRepository)

    @Provides
    fun provideObserveMessagesUseCase(messageRepository: MessageRepository): ObserveMessagesUseCase =
        ObserveMessagesUseCase(messageRepository)

    @Provides
    fun provideObserveSessionStateUseCase(sessionRepository: SessionRepository): ObserveSessionStateUseCase =
        ObserveSessionStateUseCase(sessionRepository)

    @Provides
    fun provideObserveSettingsUseCase(settingsRepository: SettingsRepository): ObserveSettingsUseCase =
        ObserveSettingsUseCase(settingsRepository)

    @Provides
    fun provideObserveThreadsUseCase(threadRepository: ThreadRepository): ObserveThreadsUseCase =
        ObserveThreadsUseCase(threadRepository)

    @Provides
    fun providePairWithQrCodeUseCase(pairingRepository: PairingRepository): PairWithQrCodeUseCase =
        PairWithQrCodeUseCase(pairingRepository)

    @Provides
    fun providePurchaseBillingPackageUseCase(billingRepository: BillingRepository): PurchaseBillingPackageUseCase =
        PurchaseBillingPackageUseCase(billingRepository)

    @Provides
    fun provideRestoreBillingPurchasesUseCase(billingRepository: BillingRepository): RestoreBillingPurchasesUseCase =
        RestoreBillingPurchasesUseCase(billingRepository)

    @Provides
    fun provideResumeSessionUseCase(sessionRepository: SessionRepository): ResumeSessionUseCase =
        ResumeSessionUseCase(sessionRepository)

    @Provides
    fun provideSendMessageUseCase(messageRepository: MessageRepository): SendMessageUseCase =
        SendMessageUseCase(messageRepository)

    @Provides
    fun provideStopTurnUseCase(messageRepository: MessageRepository): StopTurnUseCase =
        StopTurnUseCase(messageRepository)

    @Provides
    fun provideUpdateSettingsUseCase(settingsRepository: SettingsRepository): UpdateSettingsUseCase =
        UpdateSettingsUseCase(settingsRepository)

    @Provides
    fun provideValidatePairingQrUseCase(pairingRepository: PairingRepository): ValidatePairingQrUseCase =
        ValidatePairingQrUseCase(pairingRepository)
}
