package com.example.digitaldiary

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.utils.PinManager

class PinActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CHANGE_PIN = "change_pin"
    }

    private lateinit var currentPinInput: EditText
    private lateinit var pinInput: EditText
    private lateinit var confirmPinInput: EditText

    private lateinit var titleView: TextView
    private lateinit var descriptionView: TextView
    private lateinit var submitButton: Button

    private var isFirstSetup = false
    private var isChangingPin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin)

        currentPinInput = findViewById(R.id.etCurrentPin)
        pinInput = findViewById(R.id.etPin)
        confirmPinInput = findViewById(R.id.etConfirmPin)

        titleView = findViewById(R.id.tvPinTitle)
        descriptionView = findViewById(R.id.tvPinDescription)
        submitButton = findViewById(R.id.btnSubmitPin)

        isFirstSetup = !PinManager.hasPin(this)

        isChangingPin =
            intent.getBooleanExtra(EXTRA_CHANGE_PIN, false) &&
                    !isFirstSetup

        configureScreen()

        submitButton.setOnClickListener {
            handlePinSubmission()
        }
    }

    private fun configureScreen() {

        if (isFirstSetup) {
            titleView.text = getString(R.string.create_pin_title)
            descriptionView.text = getString(R.string.create_pin_description)
            submitButton.text = getString(R.string.save_pin)

            confirmPinInput.visibility = View.VISIBLE

        } else if (isChangingPin) {
            titleView.text = getString(R.string.change_pin_title)
            descriptionView.text = getString(R.string.change_pin_description)
            submitButton.text = getString(R.string.change_pin)

            currentPinInput.visibility = View.VISIBLE
            confirmPinInput.visibility = View.VISIBLE

        } else {
            titleView.text = getString(R.string.unlock_diary_title)
            descriptionView.text = getString(R.string.unlock_diary_description)
            submitButton.text = getString(R.string.unlock_diary)
        }
    }

    private fun handlePinSubmission() {

        val enteredPin = pinInput.text.toString()

        if (isFirstSetup) {
            createPin(enteredPin)

        } else if (isChangingPin) {
            changePin(enteredPin)

        } else {
            unlockDiary(enteredPin)
        }
    }

    private fun createPin(pin: String) {

        if (!isValidPin(pin)) return

        val confirmation = confirmPinInput.text.toString()

        if (pin != confirmation) {
            confirmPinInput.error = getString(R.string.pins_do_not_match)
            return
        }

        PinManager.setPin(this, pin)

        Toast.makeText(
            this,
            R.string.pin_created,
            Toast.LENGTH_SHORT
        ).show()

        openDiary()
    }

    private fun unlockDiary(pin: String) {

        if (pin.isEmpty()) {
            pinInput.error = getString(R.string.enter_pin_error)
            return
        }

        if (PinManager.verifyPin(this, pin)) {
            openDiary()
        } else {
            pinInput.error = getString(R.string.incorrect_pin)
            pinInput.text.clear()
        }
    }

    private fun changePin(newPin: String) {

        val currentPin = currentPinInput.text.toString()

        if (!PinManager.verifyPin(this, currentPin)) {
            currentPinInput.error = getString(R.string.incorrect_pin)
            return
        }

        if (!isValidPin(newPin)) return

        val confirmation = confirmPinInput.text.toString()

        if (newPin != confirmation) {
            confirmPinInput.error = getString(R.string.pins_do_not_match)
            return
        }

        PinManager.setPin(this, newPin)

        Toast.makeText(
            this,
            R.string.pin_changed,
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun isValidPin(pin: String): Boolean {

        if (!pin.matches(Regex("[0-9]{4,8}"))) {
            pinInput.error = getString(R.string.pin_requirements)
            return false
        }

        return true
    }

    private fun openDiary() {

        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_PIN_VERIFIED, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}