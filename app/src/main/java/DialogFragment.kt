// DialogFragment.kt
package app.mcevoy.syncrecordapp

import android.app.Dialog
import android.widget.EditText
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.appcompat.app.AlertDialog
import android.view.LayoutInflater
import android.widget.ToggleButton // Import ToggleButton
import com.google.android.material.textfield.TextInputEditText

class SettingsDialogFragment : DialogFragment() {

    interface OnInputListener {
        fun sendInput(inputAddress: String, serverType: ServerType)
    }

    private var inputListener: OnInputListener? = null

    companion object {
        private const val ARG_CURRENT_ADDRESS = "current_address"
        private const val ARG_CURRENT_SERVER_TYPE = "current_server_type"

        // Factory method to create an instance with pre-filled data
        fun newInstance(currentAddress: String, currentServerType: ServerType): SettingsDialogFragment {
            val fragment = SettingsDialogFragment()
            val args = Bundle()
            args.putString(ARG_CURRENT_ADDRESS, currentAddress)
            // CHANGE 1: Pass the enum as its name (String)
            args.putString(ARG_CURRENT_SERVER_TYPE, currentServerType.name)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireActivity())

        val inflater: LayoutInflater = requireActivity().layoutInflater
        val view = inflater.inflate(R.layout.dialog_settings, null)

        val textSocketAddress: TextInputEditText = view.findViewById(R.id.textSocketAddress)
        val toggleButtonServerType: ToggleButton = view.findViewById(R.id.toggleButton)

        arguments?.let {
            val currentAddress = it.getString(ARG_CURRENT_ADDRESS)
            // CHANGE 2: Retrieve the enum's name (String) and convert back to ServerType
            val currentServerTypeString = it.getString(ARG_CURRENT_SERVER_TYPE)
            val currentServerType = currentServerTypeString?.let { name -> ServerType.valueOf(name) }
                ?: ServerType.CLOUD // Provide a default if not found or invalid

            currentAddress?.let { addr -> textSocketAddress.setText(addr) }
            // Set the ToggleButton based on the current server type
            toggleButtonServerType.isChecked = (currentServerType == ServerType.LOCAL)
        }

        toggleButtonServerType.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                textSocketAddress.hint = "e.g., 192.168.1.100:3000"
            } else {
                textSocketAddress.hint = "e.g., syncrecord.eu:3000"
            }
        }
        val initialIsLocal = toggleButtonServerType.isChecked
        if (initialIsLocal) {
            textSocketAddress.hint = "e.g., 192.168.1.100:3000"
        } else {
            textSocketAddress.hint = "e.g., syncrecord.eu:3000"
        }

        return builder.setView(view)
            .setTitle("Socket Address")
            .setPositiveButton("OK") { _, _ ->
                val server = if (toggleButtonServerType.isChecked) ServerType.LOCAL else ServerType.CLOUD
                inputListener?.sendInput(textSocketAddress.text.toString().trim(), server)
            }
            .setNegativeButton("Cancel", null)
            .create()
    }

    override fun onAttach(context: android.content.Context) {
        super.onAttach(context)
        try {
            inputListener = context as OnInputListener
        } catch (e: ClassCastException) {
            throw ClassCastException("$context must implement OnInputListener")
        }
    }

    override fun onDetach() {
        super.onDetach()
        inputListener = null
    }
}



class AcousticSettingsDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireActivity())
        val view = requireActivity().layoutInflater.inflate(R.layout.dialog_acoustic_settings, null)
        val separation = view.findViewById<EditText>(R.id.separation)
        val temperature = view.findViewById<EditText>(R.id.temperature)
        val preferences = requireContext().getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE)
        separation.setText(preferences.getString("separationMm", AcousticSettings.DEFAULT_SEPARATION_MM))
        val canEditTemperature = arguments?.getBoolean("canEditTemperature", true) ?: true
        if (canEditTemperature) {
            temperature.setText(preferences.getString("temperatureC", AcousticSettings.DEFAULT_TEMPERATURE_C))
        } else {
            temperature.visibility = android.view.View.GONE
            view.findViewById<android.widget.TextView>(R.id.temperatureLabel).apply {
                labelFor = android.view.View.NO_ID
                text = "The room creator sets the temperature for all devices."
            }
        }

        val dialog = builder.setView(view)
            .setTitle("Acoustic Settings")
            .setPositiveButton("OK", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val separationMm = separation.readMeasurement(0.0)
                val temperatureC = temperature.readMeasurement(-273.15)
                if (temperatureC == -273.15) temperature.error = "Enter a temperature above −273.15 °C"
                if (separation.error != null || temperature.error != null) {
                    (if (separation.error != null) separation else temperature).requestFocus()
                    return@setOnClickListener
                }
                val previous = AcousticSettings.read(preferences)
                preferences.edit()
                    .putString("separationMm", separationMm?.toString())
                    .apply {
                        if (canEditTemperature) putString("temperatureC", temperatureC?.toString())
                    }
                    .apply()
                val updated = AcousticSettings.read(preferences)
                if (updated != previous) {
                    SocketManager.sendAcousticSettings(updated, includeTemperature = canEditTemperature)
                }
                dialog.dismiss()
            }
        }
        return dialog
    }

    private fun EditText.readMeasurement(minimum: Double): Double? {
        error = null
        val input = text.toString().trim()
        if (input.isEmpty()) return null
        val value = input.replace(',', '.').toDoubleOrNull()
        if (value == null || !value.isFinite() || value < minimum) {
            error = "Enter a number of $minimum or higher"
            return null
        }
        return value
    }
}
