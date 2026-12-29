package zip.renebula.client.duck;

import zip.renebula.client.feature.visuals.NickProtectFormatter;
import zip.renebula.client.ui.text.DynamicTextEffect;

public interface StyleTextEffectAccess {
   DynamicTextEffect nebula$getDynamicTextEffect();

   void nebula$setDynamicTextEffect(DynamicTextEffect dynamicTextEffect);

   NickProtectFormatter.LabelHolder nebula$getNickMark();

   void nebula$setNickMark(NickProtectFormatter.LabelHolder labelHolder);
}
