package asura.client.modules;

public enum Category {
	COMBAT("Combat", "Combat", "\uE2B4", "combat"),
	RENDER("Visuals", "Render", "\uE0BA", "render"),
	DISPLAY("Visuals", "Display", "\uE002", "display"),
	MOVEMENT("Player", "Movement", "\uE3B9", "movement"),
	PLAYER("Player", "Player", "\uE001", "player"),
	MISC("Miscellaneous", "Misc", "\uE002", "misc");

	public final String group;
	public final String title;
	public final String icon;
	public final String packageName;

	Category(String group, String title, String icon, String packageName) {
		this.group = group;
		this.title = title;
		this.icon = icon;
		this.packageName = packageName;
	}
}
