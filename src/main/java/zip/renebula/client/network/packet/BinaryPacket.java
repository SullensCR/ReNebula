package zip.renebula.client.network.packet;

public interface BinaryPacket {
   byte[] encodePayload();

   short getPacketId();
}
