package lab.p4c.nextup.feature.privacy.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import lab.p4c.nextup.feature.privacy.data.PrivacyConsentManager
import lab.p4c.nextup.feature.privacy.data.SharedPreferencesPrivacyConsentStorage
import lab.p4c.nextup.feature.privacy.infra.FirebaseDataCollection

@Module
@InstallIn(SingletonComponent::class)
object PrivacyModule {
    @Provides
    @Singleton
    fun providePrivacyConsentManager(@ApplicationContext context: Context) = PrivacyConsentManager(
        storage = SharedPreferencesPrivacyConsentStorage(context),
        collection = FirebaseDataCollection(context),
    )
}
