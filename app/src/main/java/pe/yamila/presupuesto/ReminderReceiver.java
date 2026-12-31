package pe.yamila.presupuesto;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Despierta a la hora del aviso, y vuelve a programarlos al reiniciar el celular o actualizar la app. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Reminders.fire(context);
    }
}
