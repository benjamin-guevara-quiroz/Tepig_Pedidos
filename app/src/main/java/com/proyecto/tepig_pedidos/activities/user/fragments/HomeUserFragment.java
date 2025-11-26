package com.proyecto.tepig_pedidos.activities.user.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.proyecto.tepig_pedidos.R;

public class HomeUserFragment extends Fragment {

    private static final String ROLE_NAME = "Explora nuestro delicioso menú";
    private static final String ROLE_DESCRIPTION = "Realiza tu pedido fácil y rápido, y disfruta del mejor sabor de Tepig Pedidos.";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        TextView roleNameTextView = view.findViewById(R.id.tv_role_name);
        TextView roleDescriptionTextView = view.findViewById(R.id.tv_role_description);

        if (roleNameTextView != null) {
            roleNameTextView.setText(ROLE_NAME);
        }
        if (roleDescriptionTextView != null) {
            roleDescriptionTextView.setText(ROLE_DESCRIPTION);
        }

        return view;
    }
}