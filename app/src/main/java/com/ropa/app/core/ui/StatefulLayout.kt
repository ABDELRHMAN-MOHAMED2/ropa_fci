package com.ropa.app.core.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.AttrRes
import com.google.android.material.button.MaterialButton
import com.ropa.app.R
import com.ropa.app.core.util.UiMessage

/**
 * Wraps every screen with the four states required by the brief:
 * loading / empty / error / content.
 *
 * XML children of this view are the "content" layer; the three state layers
 * are inflated by the view itself and always kept on top of the content.
 *
 * Usage:
 *   <com.ropa.app.core.ui.StatefulLayout android:id="@+id/stateful" ...>
 *       ...content...
 *   </com.ropa.app.core.ui.StatefulLayout>
 *
 *   stateful.showLoading()
 *   stateful.showContent()
 *   stateful.showError(description = msg, onRetry = { vm.retry() })
 */
class StatefulLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private enum class Layer { LOADING, EMPTY, ERROR, CONTENT }

    private lateinit var loadingView: View
    private lateinit var emptyView: View
    private lateinit var errorView: View

    private var stateLayer: Layer = Layer.LOADING
    private var bootstrapping = false

    init {
        bootstrapping = true
        LayoutInflater.from(context).inflate(R.layout.view_stateful_states, this, true)
        loadingView = findViewById(R.id.state_loading)
        emptyView = findViewById(R.id.state_empty)
        errorView = findViewById(R.id.state_error)
        bootstrapping = false
        applyState()
    }

    private fun stateViews(): Set<View> = setOf(loadingView, emptyView, errorView)

    private fun isStateView(child: View): Boolean = stateViews().contains(child)

    /**
     * Content children arrive AFTER init (XML inflation adds them one by one),
     * so their visibility must follow the active layer.
     */
    override fun addView(child: View?, index: Int, params: android.view.ViewGroup.LayoutParams?) {
        super.addView(child, index, params)
        if (bootstrapping || child == null || isStateView(child)) return
        child.visibility = if (stateLayer == Layer.CONTENT) View.VISIBLE else View.INVISIBLE
    }

    private fun applyState() {
        loadingView.visibility = if (stateLayer == Layer.LOADING) View.VISIBLE else View.GONE
        emptyView.visibility = if (stateLayer == Layer.EMPTY) View.VISIBLE else View.GONE
        errorView.visibility = if (stateLayer == Layer.ERROR) View.VISIBLE else View.GONE

        val top = when (stateLayer) {
            Layer.LOADING -> loadingView
            Layer.EMPTY -> emptyView
            Layer.ERROR -> errorView
            Layer.CONTENT -> return
        }
        top.bringToFront()
        (0 until childCount).map { getChildAt(it) }
            .filterNot { isStateView(it) }
            .forEach { it.visibility = View.INVISIBLE }
    }

    fun showLoading() {
        stateLayer = Layer.LOADING
        applyState()
    }

    fun showContent() {
        stateLayer = Layer.CONTENT
        loadingView.visibility = GONE
        emptyView.visibility = GONE
        errorView.visibility = GONE
        (0 until childCount).map { getChildAt(it) }
            .filterNot { isStateView(it) }
            .forEach { it.visibility = View.VISIBLE }
    }

    fun showEmpty(title: UiMessage? = null, description: UiMessage? = null) {
        bindText(emptyView, R.id.empty_title, title)
        bindText(emptyView, R.id.empty_desc, description)
        stateLayer = Layer.EMPTY
        applyState()
    }

    fun showError(
        title: UiMessage? = null,
        description: UiMessage? = null,
        onRetry: (() -> Unit)? = null,
    ) {
        bindText(errorView, R.id.error_title, title)
        bindText(errorView, R.id.error_desc, description)
        errorView.findViewById<MaterialButton>(R.id.error_retry).apply {
            visibility = if (onRetry == null) GONE else VISIBLE
            setOnClickListener { onRetry?.invoke() }
        }
        stateLayer = Layer.ERROR
        applyState()
    }

    /** Convenience: map loading/error flags onto the right layer. */
    fun render(loading: Boolean, error: UiMessage? = null, onRetry: (() -> Unit)? = null) {
        when {
            error != null -> showError(
                title = UiMessage.res(R.string.state_error_title),
                description = error,
                onRetry = onRetry,
            )

            loading -> showLoading()

            else -> showContent()
        }
    }

    private fun bindText(root: View, id: Int, message: UiMessage?) {
        root.findViewById<TextView>(id).apply {
            visibility = if (message == null) GONE else VISIBLE
            text = message?.format().orEmpty()
        }
    }
}
