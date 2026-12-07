package com.hfstudio.neiguess.client.input;

import com.hfstudio.neiguess.api.ISuggestionField;

public interface SuggestionFieldAccess {

    void neiguess$bindField(String id, ISuggestionField field);

    ISuggestionField neiguess$focusedField();
}
