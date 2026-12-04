package xplayer.xerome.xr.ui.custombuttons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import xplayer.xerome.xr.App
import xplayer.xerome.xr.database.entities.CustomButtonEntity
import xplayer.xerome.xr.preferences.preference.collectAsState
import xplayer.xerome.xr.presentation.Screen
import xplayer.xerome.xr.presentation.custombuttons.CustomButtonsScreen
import xplayer.xerome.xr.presentation.custombuttons.components.CustomButtonAddDialog
import xplayer.xerome.xr.presentation.custombuttons.components.CustomButtonDeleteDialog
import xplayer.xerome.xr.presentation.custombuttons.components.CustomButtonEditDialog
import xplayer.xerome.xr.ui.utils.LocalBackStack

@Serializable
object CustomButtonsScreen : Screen {
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val uriHandler = LocalUriHandler.current
    val viewModel = metroViewModel<CustomButtonsScreenViewModel>()
    val playerPreferences = App.graph.playerPreferences

    val primaryButtonId by playerPreferences.primaryCustomButtonId.collectAsState()
    val customButtons by viewModel.customButtons.collectAsState()
    val dialog by viewModel.dialog.collectAsState()

    CustomButtonsScreen(
      buttons = customButtons,
      primaryId = primaryButtonId,
      onClickAdd = { viewModel.showDialog(CustomButtonDialog.Create) },
      onClickRename = { viewModel.showDialog(CustomButtonDialog.Edit(it)) },
      onClickDelete = { viewModel.showDialog(CustomButtonDialog.Delete(it)) },
      onTogglePrimary = viewModel::togglePrimary,
      onClickMoveUp = viewModel::moveUp,
      onClickMoveDown = viewModel::moveDown,
      onNavigateBack = backstack::removeLastOrNull,
    )

    when (dialog) {
      is CustomButtonDialog.None -> {}

      is CustomButtonDialog.Create -> {
        CustomButtonAddDialog(
          onDismissRequest = viewModel::dismissDialog,
          onAdd = viewModel::addCustomButton,
          buttonNames = customButtons.map { it.title }.toImmutableList(),
        )
      }

      is CustomButtonDialog.Edit -> {
        val button = (dialog as CustomButtonDialog.Edit).customButton
        CustomButtonEditDialog(
          onDismissRequest = viewModel::dismissDialog,
          onEdit = { title, content, longPressContent ->
            viewModel.editButton(
              button.copy(title = title, content = content, longPressContent = longPressContent),
            )
          },
          buttonNames = customButtons.filter { it.title != button.title }
            .map { it.title }
            .toImmutableList(),
          initialState = button,
        )
      }

      is CustomButtonDialog.Delete -> {
        val button = (dialog as CustomButtonDialog.Delete).customButton
        CustomButtonDeleteDialog(
          onDismissRequest = viewModel::dismissDialog,
          onDelete = { viewModel.removeButton(button) },
          title = button.title,
        )
      }
    }
  }
}

sealed interface CustomButtonDialog {
  data object None : CustomButtonDialog
  data object Create : CustomButtonDialog
  data class Edit(val customButton: CustomButtonEntity) : CustomButtonDialog
  data class Delete(val customButton: CustomButtonEntity) : CustomButtonDialog
}
