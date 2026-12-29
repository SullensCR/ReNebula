package zip.renebula.client.duck;

public interface DragonRenderStateAccess {
   int getNebulaDragonTint();

   boolean getNebulaDungeonHidden();

   void setNebulaDragonTint(int idx);

   void setNebulaDungeonHidden(boolean flag);
}
