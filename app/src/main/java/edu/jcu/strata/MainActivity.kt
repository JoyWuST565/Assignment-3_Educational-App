package edu.jcu.strata

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.jcu.strata.presentation.StrataApp
import edu.jcu.strata.presentation.StrataViewModel
import edu.jcu.strata.ui.StrataTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as StrataApplication).repository
        setContent {
            StrataTheme {
                StrataApp(viewModel(factory = StrataViewModel.Factory(repository)))
            }
        }
    }
}
