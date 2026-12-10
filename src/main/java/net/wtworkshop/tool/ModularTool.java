package net.wtworkshop.tool;

/** Implemented by every assembled tool item; the stack's {@link ToolData} component holds the rest. */
public interface ModularTool {
   ToolType toolType();
}
