package dev.nuclr.plugin.core.lou;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import javax.swing.JPanel;

import dev.nuclr.platform.events.NuclrEventListener;
import dev.nuclr.platform.plugin.NuclrPluginCallback;
import dev.nuclr.platform.plugin.NuclrPluginContext;
import dev.nuclr.platform.plugin.NuclrResource;
import dev.nuclr.platform.plugin.QuickViewNuclrPlugin;
import lombok.extern.slf4j.Slf4j;

/**
 * Little Lou. He previews no files: the plugin is a Quick View one only because every plugin
 * has to be one of three kinds, and {@link #supports} always says no. What it really does is
 * listen on the event bus from {@link #preinit} for the {@link LouEvents} and play them in the
 * window in front.
 *
 * <p>Commander builds a template of every plugin, and may build further instances; only the
 * first one to arrive listens, so there is one Lou however many copies exist.
 */
@Slf4j
public class LittleLouPlugin implements QuickViewNuclrPlugin, NuclrEventListener {

	static final String ID = "dev.nuclr.plugin.core.lou";

	private static final Object LOCK = new Object();
	private static LittleLouPlugin performer;

	private NuclrPluginContext context;
	private LouDirector director;
	private JPanel panel;

	@Override
	public void preinit(NuclrPluginContext context) {
		this.context = context;
		if (context == null) {
			return;
		}
		Messages.use(context.getLocale());
		synchronized (LOCK) {
			if (performer == null && context.getEventBus() != null) {
				performer = this;
				director = new LouDirector(context.getSettings());
				context.getEventBus().subscribe(this);
			}
		}
	}

	@Override
	public void init() {
	}

	@Override
	public NuclrPluginContext getContext() {
		return context;
	}

	@Override
	public void unload() {
		synchronized (LOCK) {
			if (performer == this) {
				if (context != null && context.getEventBus() != null) {
					context.getEventBus().unsubscribe(this);
				}
				director.dispose();
				director = null;
				performer = null;
			}
		}
		context = null;
	}

	@Override
	public boolean isMessageSupported(String type) {
		return LouEvents.DO.equals(type) || LouEvents.SAY.equals(type) || LouEvents.HIDE.equals(type);
	}

	@Override
	public void handleMessage(Object source, String type, Map<String, Object> eventData, NuclrPluginCallback callback) {
		LouDirector live = director;
		if (live == null || disabled()) {
			return;
		}
		if (LouEvents.HIDE.equals(type) || hidden()) {
			live.hide();
			return;
		}
		LouCommand command = LouCommand.from(type, eventData);
		if (command == null) {
			log.debug("Lou does not understand {} {}", type, eventData);
			return;
		}
		live.perform(command);
	}

	/**
	 * Commander keeps a disabled plugin's template, and does not tell it it was disabled, so Lou
	 * looks at the list Plugin Management keeps; switching him off there silences him at once.
	 */
	private boolean disabled() {
		try {
			Object ids = context == null ? null : context.getSettings().get("plugins", "disabled");
			return ids instanceof Collection<?> list && list.contains(ID);
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** Whether the user hid him, from any plugin's menu: he stays away until they bring him back. */
	private boolean hidden() {
		try {
			Object value = context == null ? null : context.getSettings().get(LouEvents.SETTINGS, LouEvents.HIDDEN);
			return Boolean.TRUE.equals(value) || "true".equals(String.valueOf(value));
		} catch (RuntimeException e) {
			return false;
		}
	}

	@Override
	public boolean supports(NuclrResource resource) {
		return false;
	}

	@Override
	public JComponent panel() {
		if (panel == null) {
			panel = new JPanel();
		}
		return panel;
	}

	@Override
	public boolean openResource(NuclrResource resource, AtomicBoolean cancelled) {
		return false;
	}

	@Override
	public void closeResource() {
	}

	@Override
	public NuclrResource getCurrentResource() {
		return null;
	}

	@Override
	public boolean onFocusGained() {
		return false;
	}

	@Override
	public void onFocusLost() {
	}

	@Override
	public boolean isFocused() {
		return false;
	}

	@Override
	public String uuid() {
		return ID;
	}
}
