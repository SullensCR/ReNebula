package zip.renebula.client.ui.text;


public interface DynamicTextEffect {
   int getFallbackColor();

   default Integer resolveDynamicColor(DynamicTextContext dynamicTextContext) {
      return null;
   }

   default int computeColorArgb(DynamicTextContext dynamicTextContext) {
      return this.getFallbackColor();
   }
}
