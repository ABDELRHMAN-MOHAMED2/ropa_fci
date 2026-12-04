package com.ropa.app

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ropa.app.core.analytics.AnalyticsReporter
import com.ropa.app.data.repository.ConsentRepository
import com.ropa.app.feature.consent.ConsentDialogFragment
import com.ropa.app.feature.session.SessionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Single-activity host.
 *
 * The session + backend role decides which navigation graph is attached
 * (one graph per role, as required by the brief):
 *   no session -> nav_graph_auth
 *   user       -> nav_graph_user   (5 bottom tabs)
 *   admin      -> nav_graph_admin  (5 brand-owner tabs)
 *   super admin-> nav_graph_super_admin
 *
 * The shared bottom bar is only shown on the role graph's top-level tabs;
 * detail destinations (product, checkout, tracking...) hide it.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()

    @javax.inject.Inject
    lateinit var consentRepository: ConsentRepository

    @javax.inject.Inject
    lateinit var analytics: AnalyticsReporter

    private var consentPromptShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHost =
            supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        val navHostView = findViewById<android.view.View>(R.id.nav_host)
        val navController = navHost.navController
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        ViewCompat.setOnApplyWindowInsetsListener(navHostView) { v, insets ->
            val topBars = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            val bottomBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val bottomPadding =
                if (bottomNav.visibility == android.view.View.VISIBLE) 0 else bottomBars.bottom
            v.setPadding(topBars.left, topBars.top, topBars.right, bottomPadding)
            insets
        }
        var syncingSelection = false
        var destListener: androidx.navigation.NavController.OnDestinationChangedListener? = null

        // Cross-cutting screen tracking: the wrapper decides whether consent
        // allows the event to leave the device.
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val name = destination.route ?: resources.getResourceEntryName(destination.id)
            analytics.logScreen(name)
        }

        var activeGraphId: Int? = null
        sessionViewModel.navigationGraph.observe(this) { graphId ->
            if (graphId == null || graphId == activeGraphId) return@observe
            activeGraphId = graphId
            navController.setGraph(graphId)

            val tabs = TABS[graphId]
            if (tabs != null) {
                bottomNav.visibility = android.view.View.VISIBLE
                ViewCompat.requestApplyInsets(navHostView)
                bottomNav.menu.clear()
                bottomNav.inflateMenu(tabs.menuRes)
                bottomNav.setOnItemSelectedListener { item ->
                    if (syncingSelection) return@setOnItemSelectedListener true
                    if (navController.currentDestination?.id == item.itemId) {
                        // Re-selecting a tab pops back to its root.
                        navController.popBackStack(item.itemId, false)
                    } else {
                        navController.navigate(
                            item.itemId,
                            null,
                            androidx.navigation.NavOptions.Builder()
                                .setPopUpTo(navController.graph.startDestinationId, false)
                                .build(),
                        )
                    }
                    true
                }
                destListener?.let(navController::removeOnDestinationChangedListener)
                val listener =
                    androidx.navigation.NavController.OnDestinationChangedListener { _, destination, _ ->
                        val isTab = tabs.ids.contains(destination.id)
                        bottomNav.visibility =
                            if (isTab) android.view.View.VISIBLE else android.view.View.GONE
                        ViewCompat.requestApplyInsets(navHostView)
                        if (isTab && bottomNav.selectedItemId != destination.id) {
                            syncingSelection = true
                            bottomNav.selectedItemId = destination.id
                            syncingSelection = false
                        }
                    }
                destListener = listener
                navController.addOnDestinationChangedListener(listener)
            } else {
                destListener?.let(navController::removeOnDestinationChangedListener)
                destListener = null
                bottomNav.visibility = android.view.View.GONE
                bottomNav.setOnItemSelectedListener(null)
                ViewCompat.requestApplyInsets(navHostView)
            }
        }
    }

    private data class Tabs(val menuRes: Int, val ids: List<Int>)

    private companion object {
        val TABS = mapOf(
            R.navigation.nav_graph_user to Tabs(
                R.menu.menu_user,
                listOf(R.id.home, R.id.search, R.id.cart, R.id.favorites, R.id.account),
            ),
            R.navigation.nav_graph_admin to Tabs(
                R.menu.menu_admin,
                listOf(
                    R.id.admin_dashboard, R.id.admin_discover,
                    R.id.admin_wallet, R.id.admin_account,
                ),
            ),
            R.navigation.nav_graph_super_admin to Tabs(
                R.menu.menu_super_admin,
                listOf(
                    R.id.sa_notifications, R.id.sa_dashboard, R.id.sa_brands,
                    R.id.sa_orders, R.id.sa_account,
                ),
            ),
        )
    }
}
