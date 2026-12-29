package zip.renebula.client.feature.mining.mineshaft.nav;



import zip.renebula.client.feature.mining.mineshaft.core.ShaftPoint;
public interface MineshaftPathEvaluator {
   MineshaftPathScore evaluatePath(ShaftPoint shaftPoint, double doubleVal, double doubleVal2, boolean flag, int idx);
}
