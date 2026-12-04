package xplayer.xerome.xr.database.repository

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import xplayer.xerome.xr.database.XPlayerDatabase
import xplayer.xerome.xr.database.entities.CustomButtonEntity
import xplayer.xerome.xr.domain.custombuttons.repository.CustomButtonRepository

@Inject
@SingleIn(AppScope::class)
class CustomButtonRepositoryImpl(private val database: XPlayerDatabase) : CustomButtonRepository {
  override fun getCustomButtons(): Flow<List<CustomButtonEntity>> = database.customButtonDao().getCustomButtons()

  override suspend fun upsert(customButtonEntity: CustomButtonEntity) {
    database.customButtonDao().upsert(customButtonEntity)
  }

  override suspend fun deleteAndReindex(customButtonEntity: CustomButtonEntity) {
    database.customButtonDao().deleteAndReindex(customButtonEntity)
  }

  override suspend fun increaseIndex(customButtonEntity: CustomButtonEntity) {
    database.customButtonDao().increaseIndex(customButtonEntity)
  }

  override suspend fun decreaseIndex(customButtonEntity: CustomButtonEntity) {
    database.customButtonDao().decreaseIndex(customButtonEntity)
  }

  override suspend fun updateButton(customButtonEntity: CustomButtonEntity) {
    database.customButtonDao().updateCustomButton(customButtonEntity)
  }
}
