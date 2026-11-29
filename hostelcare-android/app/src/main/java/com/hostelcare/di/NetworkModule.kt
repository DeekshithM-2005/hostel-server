package com.hostelcare.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.hostelcare.BuildConfig
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.remote.api.AuthApi
import com.hostelcare.data.remote.api.ComplaintApi
import com.hostelcare.data.remote.api.MessApi
import com.hostelcare.data.remote.interceptor.AuthInterceptor
import com.hostelcare.data.remote.interceptor.TokenAuthenticator
import com.hostelcare.util.CertificatePinnerProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .create()
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    @Provides
    @Singleton
    fun provideAuthInterceptor(tokenStore: TokenStore): AuthInterceptor {
        return AuthInterceptor(tokenStore)
    }

    @Provides
    @Singleton
    fun provideTokenAuthenticator(tokenStore: TokenStore, gson: Gson): TokenAuthenticator {
        return TokenAuthenticator(tokenStore, gson)
    }

    @Provides
    @Singleton
    fun provideCertificatePinner(): CertificatePinner {
        return CertificatePinnerProvider.create()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor,
        certificatePinner: CertificatePinner
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .certificatePinner(certificatePinner)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(loggingInterceptor)
                }
            }
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideComplaintApi(retrofit: Retrofit): ComplaintApi {
        return retrofit.create(ComplaintApi::class.java)
    }

    @Provides
    @Singleton
    fun provideMessApi(retrofit: Retrofit): MessApi {
        return retrofit.create(MessApi::class.java)
    }

    @Provides
    @Singleton
    fun provideNotificationApi(retrofit: Retrofit): com.hostelcare.data.remote.api.NotificationApi {
        return retrofit.create(com.hostelcare.data.remote.api.NotificationApi::class.java)
    }

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): com.hostelcare.data.remote.api.UserApi {
        return retrofit.create(com.hostelcare.data.remote.api.UserApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAdminApi(retrofit: Retrofit): com.hostelcare.data.remote.api.AdminApi {
        return retrofit.create(com.hostelcare.data.remote.api.AdminApi::class.java)
    }

    @Provides
    @Singleton
    fun provideHostelApi(retrofit: Retrofit): com.hostelcare.data.remote.api.HostelApi {
        return retrofit.create(com.hostelcare.data.remote.api.HostelApi::class.java)
    }
}
