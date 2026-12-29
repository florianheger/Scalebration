package app.scalebration.scale

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ScaleModule {
    @Provides
    @Singleton
    fun scale(@ApplicationContext context: Context): Scale = BookooScale(context)
}
