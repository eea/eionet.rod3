package eionet.rod.util;

import org.apache.commons.httpclient.params.HttpConnectionParams;
import org.apache.commons.httpclient.protocol.Protocol;
import org.apache.commons.httpclient.protocol.ProtocolSocketFactory;
import org.apache.commons.httpclient.protocol.SecureProtocolSocketFactory;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * HTTPS socket factory for Commons HttpClient 3.x that also checks that the server's certificate matches the requested host name,
 * which HttpClient 3.x's own factory does not do.
 */
public class HostnameVerifyingSSLSocketFactory implements SecureProtocolSocketFactory {

    private static final Log logger = LogFactory.getLog(HostnameVerifyingSSLSocketFactory.class);

    public void register() {
        Protocol.registerProtocol("https", new Protocol("https", (ProtocolSocketFactory) this, 443));
        logger.info("Commons HttpClient 3.x https connections now check the server's host name");
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        return verifyHostname(socketFactory().createSocket(host, port));
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localAddress, int localPort) throws IOException {
        return verifyHostname(socketFactory().createSocket(host, port, localAddress, localPort));
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localAddress, int localPort, HttpConnectionParams params)
            throws IOException {

        int timeout = params == null ? 0 : params.getConnectionTimeout();
        if (timeout == 0) {
            return createSocket(host, port, localAddress, localPort);
        }

        Socket socket = new Socket();
        socket.bind(new InetSocketAddress(localAddress, localPort));
        socket.connect(new InetSocketAddress(host, port), timeout);
        return createSocket(socket, host, port, true);
    }

    @Override
    public Socket createSocket(Socket socket, String host, int port, boolean autoClose) throws IOException {
        return verifyHostname(socketFactory().createSocket(socket, host, port, autoClose));
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj.getClass().equals(getClass());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    private static SSLSocketFactory socketFactory() {
        return (SSLSocketFactory) SSLSocketFactory.getDefault();
    }

    private static Socket verifyHostname(Socket socket) {
        SSLSocket sslSocket = (SSLSocket) socket;
        SSLParameters sslParameters = sslSocket.getSSLParameters();
        sslParameters.setEndpointIdentificationAlgorithm("HTTPS");
        sslSocket.setSSLParameters(sslParameters);
        return sslSocket;
    }
}
